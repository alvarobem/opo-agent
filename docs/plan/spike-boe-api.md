# Spike P1-03: BOE consolidated legislation API

Run on 2026-12-28 against `https://boe.es/datosabiertos/api/legislacion-consolidada` (GET only, no key). Requests used `User-Agent: opo-agent-spike/0.1 (study project)` and at least 1 s between calls (0.3 s inside the full-block scan). No personal data was sent. Recorded responses are in `src/test/resources/boe/`.

## The three initial norms

| Norm | BOE id | Updated (`fecha_actualizacion`) | `fecha_vigencia` | Status |
|---|---|---|---|---|
| Constitucion Espanola | `BOE-A-1978-31229` | 20261104T091715Z | 19781229 | consolidation finished, not repealed |
| Ley 39/2015 (LPAC) | `BOE-A-2015-10565` | 20261221T075407Z | 20161002 | idem |
| Ley 40/2015 (LRJSP) | `BOE-A-2015-10566` | 20261228T105136Z | 20161002 | idem |

Metadata fields: `identificador`, `titulo`, `rango`, `departamento`, `ambito`, `fecha_disposicion`, `fecha_publicacion`, `diario_numero`, `fecha_vigencia`, `estatus_derogacion`, `estatus_anulacion`, `vigencia_agotada`, `estado_consolidacion`, `url_eli`, `url_html_consolidada`.

## Facts

| Fact | Result | Evidence |
|---|---|---|
| Index route | `/id/{id}/texto/indice` works (200, 54 KB for the Constitution, 210 blocks). The variants `/texto/bloque/indice`, `/texto` and `/indice` return 400. The "alternative route" of the official PDF was not found; no need to look further. | `indice-BOE-A-2008-7919.*` |
| Content negotiation | `Accept: application/json` or `application/xml` selects the format for metadata, index and list. Blocks are always XML. | all fixtures |
| Index JSON shape | Different from the XML: `data[0].bloque[]` with `id`, `titulo`, `fecha_actualizacion`, `url`. Prefer XML for the index so the parser handles one format. | `indice-BOE-A-2008-7919.json` |
| Block ids | `preambulo`, `tpreliminar`, `a1`, `a14`, ... (article blocks are `tipo="precepto"`; not every block is an article). | index |
| Block shape | `<bloque id tipo titulo>` with one `<version id_norma fecha_publicacion fecha_vigencia>` per version. `id_norma` is the modifying norm. Text is in `<p class="...">`; footnotes in `<blockquote><p class="nota_pie">`. | `bloque-...-a135-multiversion.xml` |
| Several versions | Present: Constitution `a13`, `a49`, `a69`, `a135`; Ley 39/2015 `a6`, `a9`, `a10`, `a28`...; Ley 40/2015 `a48`, `a50`, `a52`... | full scan of 672 blocks |
| Absent `fecha_vigencia` | **Not seen on any block version** of the three norms (0 of 672 blocks). It is absent in the metadata of 3 of the 50 norms in one list page (`BOE-A-2019-15830`, `BOE-A-2008-3959`, `BOE-A-2008-7919`), and none of their blocks lacked it either. The parser must still treat it as optional. No recorded block exists for this case; P1-04 must use a hand-built fixture, marked as synthetic. | scan + list |
| Date formats | List and metadata: `fecha_actualizacion` is `AAAAMMDDTHHmmSSZ`. Index: `AAAAMMDD`. Versions: `AAAAMMDD`. | fixtures |
| List | `/?from=AAAAMMDD&to=AAAAMMDD`. Default page size is 50 (observed). `limit=N` and `offset=N` work and pages did not overlap (`limit=5`, `offset=0` and `5`). There is no total count in the response. | `lista-limit2.json` |
| Empty or inverted range | `from` after `to` returns 200 with `"data": ""` (a string, not a list). The parser must accept it. | observed |
| Unknown norm or block | 404 with an XML body (`<status><code>404</code><text>La informacion solicitada no existe</text>`), even when JSON was requested. | `error-404.xml` |
| Unknown route | 404 with a different text ("No se ha localizado la operacion requerida."). | `error-404-unknown-route.xml` |
| Malformed request | 400 with an XML body. | observed |
| Sizes | Metadata about 1.3 KB; list page of 50 about 66 KB; index of the Constitution 54 KB (XML) or 66 KB (JSON); one block from 0.6 KB to a few KB. | curl |
| TLS | Valid certificate; no special configuration needed (a Python without root certificates failed, curl worked). | observed |

## Consequences for P1-04

- Errors have an XML body whatever `Accept` says: check the HTTP status first, then parse.
- A 404 on a norm or block is "not found"; a 200 with an empty `data` is "nothing in this range". Keep them as distinct results.
- Page the list until a page has fewer than `limit` items (there is no total).
- Parse dates per source format; do not share one formatter.
- No rate limit was hit at about 3 requests per second, but none is documented either. Keep a delay between block fetches and the generic `User-Agent`.

## Terms of reuse (`PRODUCT.md` §8.3)

Source: https://www.boe.es/informacion/aviso_legal/index.php, "Condiciones de reutilizacion" (licence type approved on 2024-06-27). Read on 2026-12-28.

- Commercial and non-commercial reuse is allowed, including modification and derived works.
- Cite the source with a link to https://www.boe.es: "Fuente de los datos: Agencia Estatal Boletin Oficial del Estado" for copies, and "Basado en datos de la Agencia Estatal Boletin Oficial del Estado" for derived works.
- Do not distort the meaning, and do not suggest the content is official or that the AEBOE sponsors the app.
- Consolidated legislation: each reused text must say it is consolidated and **informative only**.
- Show the date of the last update when the source includes it. Keep update-date metadata. Identify our own modifications as such.
- Personal data in documents must be handled under the GDPR.

Impact on the product: the app's disclaimer (invariant 10) must also carry the source citation and the last update date of each norm; consider storing `fecha_actualizacion` per norm for this.
