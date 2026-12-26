import {test, expect} from "@playwright/test";
import {randomUUID} from "node:crypto";

function pdf(name:string){
  const objects=["<< /Type /Catalog /Pages 2 0 R >>","<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 200 200] >>"];
  let text="%PDF-1.4\n% "+name+"\n";
  const offsets=objects.map((body,i)=>{
    const offset=text.length;
    text+=(i+1)+" 0 obj\n"+body+"\nendobj\n";
    return String(offset).padStart(10,"0")+" 00000 n \n";
  });
  const start=text.length;
  text+="xref\n0 4\n0000000000 65535 f \n"+offsets.join("")+"trailer\n<< /Size 4 /Root 1 0 R >>\nstartxref\n"+start+"\n%%EOF\n";
  return {name,mimeType:"application/pdf",buffer:Buffer.from(text)};
}

test("document versions, preview, pinned download, archive and restore",async({page,request})=>{
  test.setTimeout(90000);
  const email=randomUUID()+"@example.org",password=randomUUID();
  const base="http://localhost:8080/api/v1/";
  const headers:Record<string,string>={"X-StageTrack":"1"};
  await request.post(base+"auth/register",{headers,data:{email,password,firstName:"Lou",lastName:"Martin"}});
  const auth=await request.post(base+"auth/login",{headers,data:{email,password}});
  headers.Authorization="Bearer "+(await auth.json()).accessToken;
  const company=await request.post(base+"companies",{headers,data:{name:"Studio"}});
  const app=await request.post(base+"applications",{headers,data:{companyId:(await company.json()).id,title:"Stage"}});
  const route="/applications/"+(await app.json()).id;
  await page.goto("/login");
  await page.locator('[name="email"]').fill(email);
  await page.locator('[name="password"]').fill(password);
  await page.getByText("Se connecter",{exact:true}).last().click();
  await page.getByRole("link",{name:"Documents",exact:true}).click();
  await page.getByText("+ Importer un document").click();
  await page.getByLabel("Nom du document").fill("CV Web");
  await page.locator('input[type=file]').setInputFiles(pdf("first.pdf"));
  await page.getByRole("button",{name:"Importer le document"}).click();
  await expect(page.getByText("Document importé.")).toBeVisible();
  await expect(page.locator("iframe")).toHaveAttribute("src",/^blob:/);
  const path=page.url();
  await page.goto(route);
  await page.getByLabel("Document existant").selectOption({label:"CV Web"});
  await page.getByLabel("Version exacte").selectOption({label:"v1 · first.pdf"});
  await page.getByText("Associer la version").click();
  await expect(page.getByText("Version associée.")).toBeVisible();
  await page.goto(path);
  await page.getByText("Importer une nouvelle version").click();
  await page.locator('input[type=file]').setInputFiles(pdf("second.pdf"));
  await page.getByRole("button",{name:"Importer la version"}).click();
  await expect(page.getByText("Version importée.")).toBeVisible();
  await page.goto(route);
  await expect(page.getByText("CV Web · v1")).toBeVisible();
  const downloaded=page.waitForEvent("download");
  await page.getByText("Télécharger",{exact:true}).click();
  expect((await downloaded).suggestedFilename()).toBe("first.pdf");
  await page.setViewportSize({width:375,height:820});
  await page.goto("/documents");
  await page.getByText("Vue liste").click();
  await page.getByText("Actions",{exact:true}).click();
  page.on("dialog", dialog=>dialog.accept());
  await page.getByText("Archiver",{exact:true}).click();
  await expect(page.getByText("Document archivé.")).toBeVisible();
  await page.getByLabel("État",{exact:true}).selectOption("true");
  await page.getByText("Actions",{exact:true}).click();
  await page.getByText("Restaurer",{exact:true}).click();
  await expect(page.getByText("Document restauré.")).toBeVisible();
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy();
});
