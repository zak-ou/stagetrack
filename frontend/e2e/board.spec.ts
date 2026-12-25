import { expect, test, Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

const base = "http://localhost:8080/api/v1/";
async function account(page:Page) {
  const credentials = {email:randomUUID()+"@example.org",password:randomUUID()};
  const headers = {"X-StageTrack":"1"};
  const created = await page.request.post(base+"auth/register",{headers,data:{
    ...credentials, firstName:"Alix",lastName:"Martin",
  }});
  expect(created.status()).toBe(201);
  const session = await page.request.post(base+"auth/login",{headers,data:credentials});
  const token = (await session.json()).accessToken;
  return async (path:string,data:Record<string,string>)=>{
    const response = await page.request.post(base+path,{headers:{Authorization:"Bearer "+token},data});
    expect(response.status()).toBe(201);
    return (await response.json()).id as string;
  };
}

async function drag(page: Page, title:string, target:string) {
  const handle = page.getByRole("button",{name:"Déplacer "+title});
  const dest = page.locator('[data-stage="'+target+'"]');
  const a = (await handle.boundingBox())!;
  const b = (await dest.boundingBox())!;
  await page.mouse.move(a.x+a.width/2,a.y+a.height/2);
  await page.mouse.down();
  await page.mouse.move(a.x+18,a.y+5,{steps:4});
  await page.mouse.move(b.x+80,b.y+75,{steps:18});
  await expect(dest).toHaveClass(/border-(teal|rose)/);
  await page.mouse.up();
}

test("real drag, history, forbidden transition, rollback, quick actions and filters",async ({page})=>{
  test.setTimeout(60000);
  page.setDefaultTimeout(7500);
  await page.setViewportSize({width:1440,height:940});
  const create = await account(page);
  const companyId = await create("companies",{name:"Atelier Marin"});
  const other = await create("companies",{name:"Nord"});
  const jobOfferId = await create("job-offers",{companyId,title:"UX",employmentType:"INTERNSHIP"});
  const id = await create("applications",{companyId,title:"Design web",jobOfferId,priority:"HIGH"});
  await create("applications",{companyId:other,title:"Data",status:"APPLIED",appliedAt:"2020-05-03"});
  await page.goto("/board");
  const col = (status:string)=>page.locator('[data-stage="'+status+'"]');
  const card = page.locator('[data-card="'+id+'"]');
  await expect(col("DRAFT")).toContainText("Design web");
  await expect(card).toContainText("Stage");
  await expect(col("APPLIED")).toContainText("Data");
  await expect(page.locator("[data-stage]")).toHaveCount(8);
  await drag(page,"Design web","IN_REVIEW");
  await expect(page.locator("p[role=alert]")).toContainText("Transition impossible");
  await expect(col("DRAFT")).toContainText("Design web");
  let release: ()=>void = ()=>{};
  const gate = new Promise<void>(resolve=>{release=resolve;});
  await page.route("**/applications/"+id+"/status", async route=>{
    if (route.request().method()!=="PATCH") return route.continue();
    await gate;
    await route.fulfill({status:500,json:{detail:"Échec"}});
  });
  await drag(page,"Design web","APPLIED");
  await expect(col("APPLIED")).toContainText("Design web");
  release();
  await expect(page.locator("p[role=alert]")).toContainText("annulé");
  await expect(col("DRAFT")).toContainText("Design web");
  await page.unroute("**/applications/"+id+"/status");
  await drag(page,"Design web","APPLIED");
  await expect(page.getByText("Design web · Envoyée")).toBeVisible();
  await page.reload();
  await expect(col("APPLIED")).toContainText("Design web");
  await page.getByRole("combobox",{name:"Entreprise",exact:true}).selectOption(companyId);
  await expect(page.locator("[data-card]")).toHaveCount(1);
  await page.getByText("Effacer",{exact:true}).click();
  await page.getByRole("combobox",{name:"Contrat",exact:true}).selectOption("INTERNSHIP");
  await expect(page.locator("[data-card]")).toHaveCount(1);
  await page.getByText("Effacer",{exact:true}).click();
  await page.getByRole("combobox",{name:"Priorité",exact:true}).selectOption("HIGH");
  await expect(page.locator("[data-card]")).toHaveCount(1);
  await page.getByText("Effacer",{exact:true}).click();
  await page.getByLabel("Au",{exact:true}).fill("2020-05-03");
  await expect(card).toHaveCount(0);
  await page.getByText("Effacer",{exact:true}).click();
  await page.getByRole("searchbox").fill("design");
  await expect(page.locator("[data-card]")).toHaveCount(1);
  await page.setViewportSize({width:375,height:820});
  expect(await page.evaluate(()=>document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  await card.locator("summary").click();
  await card.getByRole("button",{name:/Passer à « Entretien/}).press("Enter");
  await expect(col("INTERVIEW")).toContainText("Design web");
  await card.getByRole("link",{name:"Design web"}).click();
  await expect(page.locator("ol li")).toHaveCount(3);
});

test("empty dashboard, actual analytics and custom period",async ({page})=>{
  await account(page);
  await page.goto("/dashboard");
  await expect(page.getByText("Aucune candidature sur cette période.")).toBeVisible();
  await expect(page.locator("dd")).toHaveCount(9);
  await expect(page.locator("dl")).not.toContainText(/NaN|Infinity/);
  await page.goto("/board");
  await expect(page.getByText(/Créez votre première/)).toBeVisible();
  const add = await account(page);
  const companyId = await add("companies",{name:"Quartier"});
  await add("applications",{companyId,title:"Stage Dev",status:"APPLIED"});
  await page.goto("/dashboard");
  await expect(page.locator("dd").first()).toHaveText("1");
  await expect(page.getByRole("link",{name:/Stage Dev/})).toBeVisible();
  await expect(page.locator("svg.recharts-surface")).toHaveCount(5);
  await page.getByLabel("Période").selectOption("custom");
  await page.getByLabel("Du",{exact:true}).fill("2019-01-01");
  await page.getByLabel("Au",{exact:true}).fill("2019-06-01");
  await expect(page.getByText("Aucune candidature sur cette période.")).toBeVisible();
  await page.getByLabel("Période").selectOption("7");
  await expect(page.locator("dd").first()).toHaveText("1");
});
