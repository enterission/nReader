# nReader Performance Benchmark · 1.0

Et separat, lokalt PowerShell-verktøy for Android. Ingen endring i APK, Gradle eller appens kildekode. Ingen telemetri, nettjeneste eller innsamling av personlig leseraktivitet.

## Første kjøring: lås v0.33

Referanse: nReader **0.33**, versionCode **36**, commit `8a40d45a6366706b699baa6a081e41be35909f7d`, pakkenavn `no.mangareader.app` og launcher `no.mangareader.app/.MainActivity` (verifisert mot Gradle og manifest i repoet).

Krav: Windows PowerShell 5.1 eller PowerShell 7, Android SDK Platform Tools (ADB), en Android-telefon med nReader installert. [Offisiell Platform Tools-nedlasting](https://developer.android.com/tools/releases/platform-tools). Bruk samme signerte release-variant, telefon, Android-versjon og testforhold for alle kjøringer.

1. Installer/oppdater Platform Tools, legg mappen i PATH (eller bruk `-AdbPath 'C:\Android\platform-tools\adb.exe'`).
2. Aktiver utvikleralternativer og USB-feilsøking på telefonen, koble den til via USB og godkjenn PC-en på telefonen.
3. Kjør `adb devices`. Enheten skal stå som `device`, ikke `unauthorized`. Bruk `-Serial <serial>` hvis flere enheter er tilkoblet (ikke lagret i resultatet). Kun primær Android-bruker støttes.
4. Installer v0.33 før du oppgraderer. Bruk helst en dedikert testtelefon/testprofil uten private data, samme nettforbindelse og samme innstillinger. Stopp aktive nedlastinger og lading-/temperaturvariasjoner, lukk andre tunge apper, lås opp telefonen, hold skjermen på og i portrettmodus. Åpne nReader på forsiden. For standardmålingen må du selv konfigurere appen uten biometrilås på testoppsettet; verktøyet endrer aldri sikkerhetsinnstillinger. Ikke svekk sikkerheten på en telefon med sensitive data bare for denne testen.
5. Åpne PowerShell i rotmappen til repoet:

```powershell
.\benchmarks\Benchmark.ps1 -SetBaseline -Scroll
```

Bekreft med `START`. Når skriptet ber om det, åpne den samme scrollbare forsidelisten ved toppen (ingen dialog/leser) og skriv `SCROLL`. Valgfritt: utelat `-Scroll` for en ren oppstart/restart-baseline, men samme valg må brukes ved senere sammenligning. Ti iterasjoner er standard. Appen force-stoppes, og Home/Back og eventuelt swipe brukes; verktøyet sletter ikke appdata eller cache. Det kan avbryte aktivitet i appen. Avbryt med Ctrl+C hvis nødvendig.

Første vellykkede kjøring med `-SetBaseline` låser en separat `results/baseline-v0.33.json` (kun 0.33 / 36, full cold/resume-serie, ulåst testprofil, gyldig scroll hvis valgt). Ingen tall opprettes før en reell test. Baseline kan ikke overskrives av skriptet. Ta en **privat sikkerhetskopi** av den og de øvrige resultatfilene. Ikke slett baseline for å forbedre sammenligningen. Senere v0.33-kjøringer blir separate målinger.

Hvis skriptkjøring blokkeres: undersøk filene først. For akkurat denne PowerShell-prosessen kan du bruke:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\benchmarks\Benchmark.ps1 -SetBaseline -Scroll
```

Ingen permanent endring i Windows-policy.

## Fremtidige versjoner

Installer ny release som vanlig, bruk samme testforhold, kjør:

```powershell
.\benchmarks\Benchmark.ps1 -Scroll
```

Hvis du valgte uten scrolling i baseline, utelat også `-Scroll` nå. Rapporten åpnes lokalt via standard filtilknytning. Bruk `-NoOpen` for kun å skrive filer, eller regenerer uten telefon:

```powershell
.\benchmarks\GenerateReport.ps1
```

Kjøringer lagres som separate `results/vX.Y-UTC-ID.json`. Rapporten finnes i `reports/Performance.html`; den inneholder alle lokale målinger, ingen eksterne biblioteker, og kan åpnes uten internett. Velg kjøring og historikkmåling, se rå numeriske samples, N, P90 (nearest rank), median, baseline og forrige sammenlignbare versjon. Rapporten varsler ved minst 10 % forverring for lavere-er-bedre målinger; dette er et praktisk signal, ikke en statistisk konklusjon. Ved referanseverdi 0 vises absolutt endring. Mismatch av protokoll, telefonmodell, OS/build, skjermoppsett, debug/release, nettprofil eller testparametre blokkerer prosentvis sammenligning. Samme modell/build er ikke bevis for samme fysiske telefon; bruk faktisk samme enhet.

## Parametere

| Parameter | Standard / betydning |
| --- | --- |
| `-Iterations` | 10 (3–30); bruk samme antall hver gang |
| `-SettleSeconds` | 5 sekunder etter oppstart/gjenopptakelse |
| `-BackgroundSeconds` | 5 sekunder før gjenopptakelse |
| `-Network online\|offline` | online; beskriver faktisk manuelt valgt nettstatus, endrer ikke nett |
| `-LockProfile unlocked\|biometric` | unlocked; beskriver manuelt valgt oppsett. Biometric måler bare dispatch/første frame, ikke godkjent opplåsing, og kan ikke låse baseline |
| `-Scroll` | opt-in: 5 repeterbare sveip nedover, 5 oppover |
| `-SetBaseline` | eksplisitt lagring av første gyldige v0.33-referanse |
| `-Serial` / `-AdbPath` | velg enhet / adb.exe |
| `-NoOpen` | ikke åpne rapporten |

## Målinger og begrensninger

| Felt | Metode og begrensninger |
| --- | --- |
| Kaldstart | Force-stop, bekreft fravær av prosess, `am start -W` TotalTime. Kald prosess, **ikke** tom cache eller kald OS-diskcache. |
| Varmstart | Back fra landingsaktivitet, behold PID, start igjen; kun Android-bekreftet WARM. Android 12+ sender ofte launcher-Back til bakgrunnen (HOT), så varmstart kan være utilgjengelig. |
| Gjenopptakelse | Home, fast pause, samme PID, launcher-dispatch med ADB og verifisert foreground. Måler ADB round-trip/proxy inkl. host/USB, ikke faktisk readiness eller innhold/biometri. |
| RAM | PSS fra `dumpsys meminfo` i MiB etter fast ventetid. |
| CPU | `dumpsys cpuinfo` app-prosessens rapporterte prosent, ikke presist CPU-tidsintervall. Kan mangle, >100 % er mulig på flere kjerner. |
| Rendering | Opt-in sveip; `dumpsys gfxinfo ... reset` før målingen. Total frames, jank-andel og frame P95. Androids definisjon, ikke identisk med Perfetto/Macrobenchmark. Appens listeposisjon og innhold må standardiseres manuelt. |
| APK | Sum av installerte base-/split-APK-er på enheten (MiB), ikke størrelsen på en GitHub ZIP eller original nedlasting. |
| Cache | `run-as ... du -sk cache` måler størrelsen på cache-katalogen (kun debug der tillatt), ikke brukerdata, filer eller all lagring. Release gir normalt null (utilgjengelig). |
| Nettverk | Differanse i legacy kernel `xt_qtaguid` trafikkregnskap for appens UID, untagged rader. På nyere Android er dette vanligvis sperret; da står feltet utilgjengelig. Inkluderer appens samlede trafikk under testen, ikke API-URL-er. |
| Stabilitet | Nye package-specific historiske exit-info-oppføringer med årsak crash/native crash/ANR. Kan mangle på eldre Android; ANR som ikke avslutter prosessen fanges ikke, og exit-historikk kan rullere. Null betyr utilgjengelig, 0 betyr ingen nye slike registrerte exits. |

Biometri, faktisk "home content ready", HTTP-responstid, cache hits og om bilder re-fetches kan ikke verifiseres pålitelig med denne black-box-testen. For biometrisk oppførsel: egen manuell kontroll på telefonen, ikke automatisk autentisering. Ingen automatisk cache-sletting, root, installasjon, endring av systemvalg eller omgåelse av lås. Testen samler kun numeriske målinger, versjons- og generell enhetskonfigurasjon; ingen skjermbilder, UI-dumps, leserhistorikk, API-nøkler, URL-er, logcat, konto- eller enhetsserienummer. ADB-diagnostikk behandles i minnet; kun de spesifiserte feltene lagres. Resultater/rapporter ignoreres av Git. Ikke del dem hvis du ikke ønsker å dele enhetsmodell og build.

## Verifisering

```powershell
.\benchmarks\Test-Benchmark.ps1
```

Valgfri rapporttest (krever Node.js): `node benchmarks/Test-Report.js`. Den bruker syntetiske fixtures i minnet, ikke ekte målinger.

Tester syntetiske parser-inputs, manglende verdier, median/P90 og uoverskrivbar skriving; de skriver ingen målefiler. Fysisk enhet kreves for å validere Android-kommandoer og faktiske tall. Protokoll 1.0 skal beholdes for sammenlignbarhet; ved vesentlig metodeendring må protokollversjonen økes, uten å overskrive v0.33. Det nye oppsettet kan ikke presenteres som direkte sammenlignbart med gammel baseline.
