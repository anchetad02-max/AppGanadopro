const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "rancher_alice";
const BOB_UID = "rancher_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedAliceCow(animalId = "cow_1") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const t = pastDate(10000);
    await ctx.firestore()
      .collection("users").doc(ALICE_UID)
      .collection("animals").doc(animalId)
      .set({
        userId: ALICE_UID,
        arete: "ARE-001",
        nombre: "Mariposa",
        categoria: "VACA",
        raza: "Holstein",
        sexo: "HEMBRA",
        estadoSalud: "SANO",
        estadoReproductivo: "VACIA",
        pesoActualKg: 480.0,
        createdAt: t,
        updatedAt: t,
      });
  });
}

test("Unauthenticated user cannot read or write any livestock collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("animals").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_x").set({
      userId: ALICE_UID,
      arete: "ARE-999",
      nombre: "Intrusa",
      categoria: "VACA",
      raza: "Brahman",
      sexo: "HEMBRA",
      estadoSalud: "SANO",
      estadoReproductivo: "VACIA",
      pesoActualKg: 400.0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's herd or logs", async () => {
  await seedAliceCow("cow_1");
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("animals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_1").update({
      nombre: "Robada",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vaccinations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pregnancies").get());
});

test("Owner can create, list, partial-update, and sync Animal with Kotlin-mirrored payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(5000);

  // Valid create (no @DocumentId `id`, optional blank fields omitted)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_1").set({
      userId: ALICE_UID,
      arete: "ARE-101",
      nombre: "Lucero",
      categoria: "VACA",
      raza: "Holstein",
      sexo: "HEMBRA",
      lote: "Potrero Norte",
      estadoSalud: "SANO",
      estadoReproductivo: "VACIA",
      pesoActualKg: 450.0,
      fechaUltimoPeso: "2026-12-03",
      promedioLecheKgDia: 22.5,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject out-of-range promedioLecheKgDia
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_milk_invalid").set({
      userId: ALICE_UID,
      arete: "ARE-104",
      nombre: "Exceso",
      categoria: "VACA",
      raza: "Holstein",
      sexo: "HEMBRA",
      estadoSalud: "SANO",
      estadoReproductivo: "VACIA",
      pesoActualKg: 450.0,
      promedioLecheKgDia: 200.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra `id` field or future timestamp or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_2").set({
      id: "cow_2",
      userId: ALICE_UID,
      arete: "ARE-102",
      nombre: "Estrella",
      categoria: "VACA",
      raza: "Gyr",
      sexo: "HEMBRA",
      estadoSalud: "SANO",
      estadoReproductivo: "VACIA",
      pesoActualKg: 420.0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_3").set({
      userId: ALICE_UID,
      arete: "ARE-103",
      nombre: "Futura",
      categoria: "VACA",
      raza: "Gyr",
      sexo: "HEMBRA",
      estadoSalud: "SANO",
      estadoReproductivo: "VACIA",
      pesoActualKg: 420.0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Action 2: Weight sync partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_1").update({
      pesoActualKg: 462.5,
      fechaUltimoPeso: "2026-12-03",
      updatedAt: pastDate(1000),
    })
  );

  // Action 3: Reproductive status sync partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_1").update({
      estadoReproductivo: "PRENADA",
      fechaProbableParto: "2027-09-12",
      updatedAt: pastDate(800),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("cow_1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // ENGORDE animal requires fechaRegistro
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("engorde_bad").set({
      userId: ALICE_UID,
      arete: "Toro Engorde",
      nombre: "Toro Engorde",
      categoria: "ENGORDE",
      raza: "Brahman",
      sexo: "MACHO",
      estadoSalud: "SANO",
      estadoReproductivo: "NO_APLICA",
      pesoActualKg: 360.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("engorde_1").set({
      userId: ALICE_UID,
      arete: "Novillo 08",
      nombre: "Novillo 08",
      categoria: "ENGORDE",
      clasificacionEngorde: "NEGOCIO",
      raza: "Brahman",
      sexo: "MACHO",
      fechaRegistro: "2026-12-05",
      fechaNacimiento: "2025-03-10",
      estadoSalud: "SANO",
      estadoReproductivo: "NO_APLICA",
      pesoActualKg: 385.0,
      fechaUltimoPeso: "2026-12-05",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("engorde_1").update({
      clasificacionEngorde: "PROPIOS",
      updatedAt: pastDate(400),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").doc("engorde_1").update({
      clasificacionEngorde: "OTRO",
      updatedAt: pastDate(300),
    })
  );

  // Owner list query aligned with LivestockRepository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("animals").orderBy("updatedAt", "desc").get()
  );
});

test("Vaccinations & Weight records require existing animal and validate bounds", async () => {
  await seedAliceCow("cow_1");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t = pastDate(2000);

  // Valid vaccination
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaccinations").doc("vac_1").set({
      userId: ALICE_UID,
      animalId: "cow_1",
      animalArete: "ARE-001",
      animalNombre: "Mariposa",
      vacuna: "Fiebre Aftosa",
      dosis: "5 ml SC",
      fechaAplicacion: "2026-12-03",
      proximaDosis: "2027-06-03",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Orphaned vaccination referencing nonexistent animal fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaccinations").doc("vac_orphan").set({
      userId: ALICE_UID,
      animalId: "missing_cow",
      animalArete: "ARE-000",
      animalNombre: "Fantasma",
      vacuna: "Rabia",
      dosis: "2 ml",
      fechaAplicacion: "2026-12-03",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid weight record
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weights").doc("w_1").set({
      userId: ALICE_UID,
      animalId: "cow_1",
      animalArete: "ARE-001",
      animalNombre: "Mariposa",
      pesoKg: 492.5,
      fechaPesaje: "2026-12-03",
      condicionCorporal: 4,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Out-of-bounds body condition score (>5) fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("weights").doc("w_bad").set({
      userId: ALICE_UID,
      animalId: "cow_1",
      animalArete: "ARE-001",
      animalNombre: "Mariposa",
      pesoKg: 492.5,
      fechaPesaje: "2026-12-03",
      condicionCorporal: 7,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid spray bath (baño de aspersión)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("spray_baths").doc("sb_1").set({
      userId: ALICE_UID,
      animalId: "cow_1",
      animalArete: "ARE-001",
      animalNombre: "Mariposa",
      componente: "Amitraz 12.5%",
      dosis: "20 ml / 20 L",
      fechaAplicacion: "2026-12-03",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Orphaned spray bath referencing nonexistent animal fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("spray_baths").doc("sb_orphan").set({
      userId: ALICE_UID,
      animalId: "missing_cow",
      animalArete: "ARE-000",
      animalNombre: "Fantasma",
      componente: "Cipermetrina",
      dosis: "1 ml / L",
      fechaAplicacion: "2026-12-03",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Cross-user isolation on spray_baths
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("spray_baths").get());
});

test("Inseminations, Pregnancies, and Calvings enforce lifecycle and terminal state locking", async () => {
  await seedAliceCow("cow_1");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t = pastDate(3000);

  // Create pending insemination
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inseminations").doc("ins_1").set({
      userId: ALICE_UID,
      vacaId: "cow_1",
      vacaArete: "ARE-001",
      vacaNombre: "Mariposa",
      fechaInseminacion: "2026-12-03",
      tipoServicio: "ARTIFICIAL",
      toroRaza: "Angus #412",
      resultado: "PENDIENTE",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Confirm insemination outcome to POSITIVA
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inseminations").doc("ins_1").update({
      resultado: "POSITIVA",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: cannot flip POSITIVA back to NEGATIVA
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inseminations").doc("ins_1").update({
      resultado: "NEGATIVA",
      updatedAt: pastDate(500),
    })
  );

  // Create pregnancy
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pregnancies").doc("preg_1").set({
      userId: ALICE_UID,
      vacaId: "cow_1",
      vacaArete: "ARE-001",
      vacaNombre: "Mariposa",
      inseminationId: "ins_1",
      fechaConfirmacion: "2026-12-03",
      fechaProbableParto: "2027-09-12",
      toroPadre: "Angus #412",
      mesesGestacion: 2,
      estado: "ACTIVA",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Update pregnancy to FINALIZADA
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pregnancies").doc("preg_1").update({
      estado: "FINALIZADA",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: cannot revert FINALIZADA to ACTIVA
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pregnancies").doc("preg_1").update({
      estado: "ACTIVA",
      updatedAt: pastDate(300),
    })
  );

  // Create calving in EN_PROCESO
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calvings").doc("calv_1").set({
      userId: ALICE_UID,
      vacaId: "cow_1",
      vacaArete: "ARE-001",
      vacaNombre: "Mariposa",
      pregnancyId: "preg_1",
      fechaParto: "2026-12-03",
      estadoParto: "EN_PROCESO",
      tipoParto: "NORMAL",
      criasVivas: 0,
      sexoCria: "NO_APLICA",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Complete calving
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calvings").doc("calv_1").update({
      estadoParto: "COMPLETADO",
      tipoParto: "NORMAL",
      criasVivas: 1,
      sexoCria: "HEMBRA",
      pesoCriaKg: 35.5,
      observaciones: "Parto sin complicaciones",
      updatedAt: pastDate(200),
    })
  );

  // Terminal state lock: cannot reopen COMPLETADO calving
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calvings").doc("calv_1").update({
      estadoParto: "EN_PROCESO",
      updatedAt: pastDate(100),
    })
  );
});
