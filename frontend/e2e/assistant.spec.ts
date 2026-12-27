import {test,expect} from "@playwright/test";
import {randomUUID} from "node:crypto";

test("private assistant, calendar, consent, scoring and draft review",async({page,request})=>{
  test.setTimeout(90000);
  const base="http://localhost:8080/api/v1/";
  const headers:Record<string,string>={"X-StageTrack":"1"};
  const login={email:randomUUID()+"@example.org",password:randomUUID()};
  await request.post(base+"auth/register",{headers,data:{...login,firstName:"Anne",lastName:"Test"}});
  const session=await request.post(base+"auth/login",{headers,data:login});
  headers.Authorization="Bearer "+(await session.json()).accessToken;
  const company=await request.post(base+"companies",{headers,data:{name:"Studio"}});
  const job=await request.post(base+"job-offers",{headers,data:{
    companyId:(await company.json()).id,title:"Développeur",description:"Java et SQL demandés"
  }});
  const offer=(await job.json()).id;
  const version=randomUUID(),docId=randomUUID();
  await page.route("**/api/v1/documents?type=CV**",r=>r.fulfill({json:{items:[{id:docId,name:"CV Java"}],total:1}}));
  await page.route("**/api/v1/documents/"+docId+"/versions",r=>r.fulfill({json:[{id:version,versionNumber:2,originalFileName:"test.pdf"}]}));
  let analysisCount=0;
  await page.route("**/api/v1/ai/cv-matching",r=>{
    expect(r.request().postDataJSON()).toMatchObject({jobOfferId:offer,documentVersionId:version,consent:true});
    analysisCount++;
    return r.fulfill({json:{id:randomUUID(),type:"CV_MATCHING",result:{score:50,criteria:[{status:"MATCH",requirement:"Java",evidence:"Projet Java"}]}}});
  });
  await page.route("**/api/v1/ai/generate/message",r=>r.fulfill({json:{id:randomUUID(),type:"FOLLOW_UP",content:"Bonjour",language:"FR"}}));
  await page.goto("/login");
  await page.locator('[name=email]').fill(login.email);
  await page.locator('[name=password]').fill(login.password);
  await page.getByRole("button",{name:"Se connecter"}).click();
  await page.getByRole("link",{name:"Assistant IA",exact:true}).click();
  await page.getByText("Quelles candidatures dois-je relancer ?").click();
  await page.getByRole("button",{name:"Envoyer"}).click();
  await expect(page.locator("article").getByRole("paragraph").filter({hasText:/Relances en retard \(UTC\)/})).toBeVisible();
  await page.goto("/offers/"+offer);
  await page.getByText("Comparer avec mon CV").click();
  await page.getByLabel("CV requis").selectOption(docId);
  await page.getByLabel("Version du CV").selectOption(version);
  const run=page.getByText("Lancer l’analyse");
  await expect(run).toBeDisabled();
  await page.getByRole("checkbox").check();
  await run.click();
  await expect(page.getByText("50 / 100")).toBeVisible();
  expect(analysisCount).toBe(1);
  await page.setViewportSize({width:375,height:820});
  await page.goto("/ai/generations?type=FOLLOW_UP&offer="+offer);
  await page.getByText("Générer le texte").click();
  const editor=page.getByLabel(/Relance · FR/);
  await editor.fill("Bonjour, voici ma correction.");
  await expect(editor).toHaveValue("Bonjour, voici ma correction.");
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy();
});
