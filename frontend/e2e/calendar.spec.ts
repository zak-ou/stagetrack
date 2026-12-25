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

test.use({timezoneId:"Europe/Paris"});

test("schedule, confirm interview, reschedule, notify and complete",async ({page})=>{
  test.setTimeout(95000);
  page.setDefaultTimeout(12000);
  const create = await account(page);
  const companyId = await create("companies",{name:"Atelier"});
  const applicationId = await create("applications",{title:"Java",companyId,status:"APPLIED",appliedAt:"2025-05-04"});
  const click = (name:string)=>page.getByRole("button",{name,exact:true}).click();
  const link = (name:string)=>page.getByRole("link",{name,exact:true}).click();
  page.on("dialog",dialog=>dialog.accept());
  await page.goto("/applications/"+applicationId);
  await link("Planifier un entretien");
  await expect(page.locator('[name="title"]')).toHaveValue("Entretien · Java");
  await page.locator('[name="startAt"]').fill("2035-06-19T11:00");
  await page.locator('[name="duration"]').fill("45");
  await page.locator('[name="meetingUrl"]').fill("https://example.org/call");
  await click("Ajouter un rappel");
  await page.getByRole("combobox",{name:"Quand"}).selectOption("custom");
  await page.getByLabel("Date du rappel").fill("2020-01-01T10:00");
  await click("Enregistrer l’événement");
  await expect(page.getByText("Événement enregistré.")).toBeVisible();
  await expect(page.locator(".fc-event").first()).toContainText("Entretien");
  await page.locator(".fc-timeGridWeek-button").click();
  await expect(page.locator(".fc-timeGridWeek-view")).toBeVisible();
  await page.locator(".fc-listMonth-button").click();
  await page.locator(".fc-list-event").first().click();
  await expect(page.locator('[name="startAt"]')).toHaveValue("2035-06-19T11:00");
  await expect(page.locator('[name="duration"]')).toHaveValue("45");
  await page.locator('[name="startAt"]').fill("2035-06-20T12:00");
  await click("Enregistrer l’événement");
  await expect(page.getByText("Événement enregistré.")).toBeVisible();
  await page.goto("/applications/"+applicationId);
  await expect(page.locator("ol li").last()).toContainText("Entretien");
  await link("Programmer une relance");
  await expect(page.locator('[name="startAt"]')).toHaveValue("2025-05-11T09:00");
  await click("Enregistrer l’événement");
  await expect(page.getByText("Événement enregistré.")).toBeVisible();
  await page.goto("/reminders");
  await link("Relance · Java");
  await click("Marquer comme terminé");
  await expect(page.getByText("Événement terminé.")).toBeVisible();
  await page.goto("/notifications");
  await expect(page.getByRole("heading",{name:"Entretien · Java"})).toBeVisible({timeout:55000});
  await click("Marquer comme lue");
  await expect(page.getByRole("link",{name:"Notifications · 0 non lues"})).toBeVisible();
  await link("Voir l’événement →");
  await expect(page.locator('[name="startAt"]')).toHaveValue("2035-06-20T12:00");
  await click("Annuler l’événement");
  await expect(page.getByText("Événement annulé.")).toBeVisible();
});

test("notification preferences, real offer deadlines, dashboard and mobile calendar",async ({page})=>{
  const create = await account(page);
  const companyId = await create("companies",{name:"Atelier"});
  const tomorrow = new Date(Date.now()+86400000).toISOString().slice(0,10);
  await create("job-offers",{companyId,title:"Stage QA",deadline:tomorrow});
  await create("events",{title:"Point RH",type:"INTERVIEW",startAt:tomorrow+"T16:00:00Z",endAt:tomorrow+"T17:00:00Z"});
  await page.goto("/settings/notifications");
  const toggle = page.getByRole("checkbox");
  await expect(toggle).toBeEnabled();
  await expect(toggle).not.toBeChecked();
  await toggle.check();
  await expect(page.getByRole("status")).toHaveText("Préférences enregistrées.");
  await page.reload();
  await expect(toggle).toBeChecked();
  await page.goto("/dashboard");
  await expect(page.getByRole("link",{name:/Stage QA/}).first()).toBeVisible();
  await expect(page.getByRole("link",{name:"Point RH"})).toBeVisible();
  await page.setViewportSize({width:375,height:820});
  await page.goto("/calendar?date="+tomorrow);
  await page.getByRole("combobox",{name:"Type"}).selectOption("APPLICATION_DEADLINE");
  await page.locator(".fc-listMonth-button").click();
  await expect(page.locator(".fc-list-event")).toContainText("Stage QA");
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy();
  await page.locator(".fc-list-event").click();
  await expect(page.getByRole("link",{name:"Programmer un rappel"})).toBeVisible();
});
