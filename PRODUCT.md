# Preparador de oposiciones con IA: documento de producto

**Versión** 0.1 (borrador) · **Fecha** 23-12-2026 · **Nombre en clave** *Vigente*

---

## 1. Resumen

Agente personal que prepara oposiciones y **no se queda desactualizado**: vigila el BOE, genera preguntas citando el artículo exacto, entrena con repaso espaciado y, cuando cambia una norma, retira las preguntas afectadas.

Es a la vez una herramienta de uso diario y un proyecto de aprendizaje de Spring AI (RAG, tools, agentes, MCP, evals y observabilidad).

### 1.1 Problema

- La legislación cambia y los test y apuntes se quedan obsoletos sin que nadie avise.
- Seguir convocatorias, plazos y listas obliga a revisar boletines a mano.
- Un chat genérico puede inventar artículos o responder con una redacción derogada.

### 1.2 Propuesta de valor

Cada pregunta y cada explicación está **anclada a una versión concreta de un artículo**. Si esa versión deja de estar vigente, el sistema lo sabe.

## 2. Usuarios y alcance

- **Usuario único (v1):** el propio desarrollador, opositando.
- **Oposición:** configurable. Se empieza con materias comunes (Constitución, Ley 39/2015 y Ley 40/2015).

### 2.1 Objetivos

1. Estudiar con él al menos 4 días por semana.
2. Que ninguna pregunta servida carezca de artículo de respaldo.
3. Tener evals reproducibles que bloqueen regresiones.
4. Poder enseñarlo en una entrevista con una demo de 5 minutos.

### 2.2 Fuera de alcance (v1)

- Multiusuario, registro y pagos.
- App móvil nativa (la interfaz es Telegram y una web mínima).
- Boletines autonómicos y provinciales.
- Preparación de pruebas físicas, psicotécnicos o problemas numéricos.
- Temarios de academias u otro material con derechos de terceros.

## 3. Casos de uso

| ID | Como opositor quiero... | Ejemplo |
|---|---|---|
| CU1 | preguntar dudas y recibir citas | "¿Qué plazo hay para el recurso de alzada?" |
| CU2 | hacer test por tema | "10 preguntas del Título I de la Constitución" |
| CU3 | hacer simulacros cronometrados | 100 preguntas con penalización configurable |
| CU4 | repasar mis fallos | Sesión diaria de repaso espaciado |
| CU5 | enterarme de convocatorias | "Convocatoria nueva: plazo hasta el día X" |
| CU6 | saber qué ha cambiado | "Se modificó el art. N: 6 preguntas retiradas" |
| CU7 | planificar el temario | "Examen en 5 meses, 8 horas semanales" |
| CU8 | usarlo desde otro cliente de IA | Claude u otro, conectado por MCP |

## 4. Requisitos funcionales

Prioridad: **M** imprescindible (MVP), **S** importante, **C** deseable.

| ID | Requisito | Pri. | Criterio de aceptación |
|---|---|---|---|
| RF01 | Ingesta de normas consolidadas | M | Cada artículo queda guardado con sus versiones y fechas; reingestar no duplica |
| RF02 | Chat con citas | M | Toda respuesta cita norma y artículo; sin respaldo, contesta "no lo sé" |
| RF03 | Generación de preguntas | M | 4 opciones, 1 correcta, explicación y cita literal verificable |
| RF04 | Verificación de preguntas | M | Ninguna se sirve sin superar la verificación |
| RF05 | Test y corrección | M | Guarda respuesta, acierto y tiempo |
| RF06 | Marcar pregunta como mala | M | Se retira y pasa al dataset de evals |
| RF07 | Repaso espaciado | S | Las falladas reaparecen con intervalos crecientes |
| RF08 | Vigilancia del BOE (II.B) | S | Avisa una sola vez por anuncio relevante |
| RF09 | Auditoría de cambios | S | Al cambiar un artículo, sus preguntas pasan a "en revisión" |
| RF10 | Consulta a una fecha | S | Permite responder según la ley vigente en una fecha dada |
| RF11 | Plan de estudio | C | Se reajusta según avance y fallos |
| RF12 | Servidor MCP | S | Las tools del apartado 7 funcionan desde un cliente externo |
| RF13 | Calendario | C | Crea plazos solo con confirmación del usuario |
| RF14 | Simulacro oral | C | El tutor pregunta, repregunta y evalúa |

## 5. Agentes

Regla de diseño: **solo es agente lo que necesita decidir**. El resto es código normal.

| Componente | Tipo | Entrada | Salida |
|---|---|---|---|
| Ingestor | Proceso programado | API del BOE | Artículos y versiones |
| Auditor de cambios | Proceso determinista | Versiones nuevas | Preguntas en revisión |
| Vigía | LLM como clasificador | Sumario diario | Avisos filtrados |
| Generador | Agente | Artículos | Preguntas candidatas |
| Verificador | Agente independiente | Pregunta y artículo | Aprobada o rechazada con motivo |
| Tutor | Agente conversacional | Dudas e historial | Explicaciones con cita |
| Planificador | Agente (v2) | Fecha, horas, progreso | Plan semanal |

### 5.1 Ciclo generador y verificador

1. El generador recibe uno o varios artículos vigentes.
2. Devuelve salida estructurada (objeto Java tipado).
3. Comprobaciones en código: la cita existe literalmente, hay 4 opciones distintas y una sola marcada.
4. El verificador responde la pregunta **sin ver la solución**, con el artículo delante.
5. Si discrepa o ve dos respuestas válidas, se rechaza. Máximo 2 reintentos.

## 6. RAG

- **Fragmentación:** un fragmento por artículo (bloque del BOE). Los artículos largos se dividen por apartados y conservan la referencia al artículo.
- **Metadatos:** norma, bloque, título, capítulo, versión, `in_force_from`, `in_force_until`, tema.
- **Búsqueda híbrida:** vectorial (pgvector) y texto completo de PostgreSQL en español, fusionadas con *Reciprocal Rank Fusion*. La fusión se implementa en el proyecto.
- **Referencia directa:** "art. 122 de la 39/2015" se resuelve por consulta exacta, sin embeddings.
- **Filtro temporal:** por defecto solo versiones vigentes.
- **Reranking:** opcional. Se activa solo si las evals demuestran que mejora.
- **Embeddings:** locales con ONNX y un modelo multilingüe (candidato: `multilingual-e5-small`, 384 dimensiones). Los modelos e5 esperan los prefijos `query:` y `passage:`.

## 7. Tools y MCP

### 7.1 Tools internas

| Tool | Efecto | Confirmación |
|---|---|---|
| `buscar_articulo(consulta, fecha?)` | Lectura | No |
| `obtener_articulo(norma, articulo, fecha?)` | Lectura | No |
| `generar_test(tema, n, dificultad)` | Crea preguntas | No |
| `registrar_respuesta(pregunta, opcion)` | Escritura | No |
| `repasos_pendientes()` | Lectura | No |
| `convocatorias(filtro)` | Lectura | No |
| `cambios_desde(fecha)` | Lectura | No |
| `crear_recordatorio(fecha, texto)` | Escritura externa | **Sí** |

### 7.2 Servidor MCP

Expone `buscar_articulo`, `obtener_articulo`, `generar_test`, `convocatorias` y `cambios_desde` por Streamable HTTP, con autenticación por token y límite de peticiones.

### 7.3 Cliente MCP

Conecta con un servidor de calendario. Telegram se integra como canal propio de la aplicación, no como tool MCP.

## 8. Fuentes de datos

### 8.1 API de legislación consolidada

Base: `https://boe.es/datosabiertos/api/legislacion-consolidada` (solo GET).

| Ruta | Uso | Formato |
|---|---|---|
| `/?from=AAAAMMDD&to=AAAAMMDD` | Normas actualizadas en un rango | JSON, XML |
| `/id/{id}/metadatos` | Datos de la norma | JSON, XML |
| `/id/{id}/texto/indice` | Índice de bloques | JSON, XML |
| `/id/{id}/texto/bloque/{id_bloque}` | Un bloque con todas sus versiones | **Solo XML** |

Detalles a tener en cuenta:

- `limit` vale 50 por defecto.
- `fecha_actualizacion` llega como `AAAAMMDDTHHmmSSZ` en la lista y como `AAAAMMDD` en el índice.
- `fecha_vigencia` de cada versión es opcional: hay que prever qué hacer si falta.
- El PDF oficial muestra dos rutas distintas para el índice; la tabla de endpoints indica `/texto/indice`. Verificar en la primera tarea.

### 8.2 API de sumarios

`GET https://boe.es/datosabiertos/api/boe/sumario/{AAAAMMDD}` con cabecera `Accept`. Interesa la sección II.B (oposiciones y concursos). El BOE no se publica los domingos, salvo números extraordinarios, así que un 404 se debe tratar como "sin boletín".

### 8.3 Condiciones

Revisar y cumplir las condiciones de reutilización de la AEBOE. Los textos consolidados son **informativos**: la referencia jurídica es la publicación oficial. La aplicación debe indicarlo.

## 9. Algoritmo de auditoría de cambios

1. Cada día, pedir las normas con actualización desde la última ejecución correcta.
2. Quedarse con las que están en el temario.
3. Por cada bloque cambiado, comparar el texto de la versión nueva con la guardada.
4. Si cambia: cerrar la versión anterior, guardar la nueva y reindexar.
5. Pasar a "en revisión" las preguntas ancladas a la versión anterior.
6. Volver a verificarlas contra la versión nueva: se reactivan, se regeneran o se retiran.
7. Enviar un resumen al usuario.

Una versión publicada pero todavía no vigente se guarda y **no se activa hasta su fecha**.

## 10. Arquitectura

```mermaid
flowchart LR
  U[Telegram / Web] --> APP[Spring Boot + Spring AI]
  EXT[Cliente MCP externo] --> MCP[Servidor MCP]
  MCP --> APP
  APP --> LLM[Proveedor LLM configurable]
  APP --> EMB[Embeddings ONNX locales]
  APP --> DB[(PostgreSQL + pgvector)]
  JOB[Tareas programadas] --> APP
  APP --> BOE[API del BOE]
  APP --> CAL[Calendario por MCP]
  APP --> OBS[OpenTelemetry]
```

Monolito modular, con estos módulos: `ingestion`, `rag`, `questions`, `study`, `watchdog`, `canales`, `mcp`, `evals`.

### 10.1 Stack

| Capa | Elección |
|---|---|
| Lenguaje | Java 25 |
| Framework | Spring Boot 4.2 y Spring AI 2.1.1 o superior |
| Memoria conversacional | Session API (`ChatMemory` está obsoleta) |
| Base de datos | PostgreSQL con pgvector, migraciones con Flyway |
| Canal | Bot de Telegram con *long polling* (sin abrir puertos) |
| LLM | Configurable. Empezar con una capa gratuita (Groq o Mistral), revisando condiciones y cuotas |
| Orquestación | `ChatClient` y advisors. Spring AI Agent (en incubación) como experimento posterior |
| Pruebas | JUnit y Testcontainers |
| CI/CD | GitHub Actions y Docker Compose |

Nota sobre Gemini: sus condiciones exigen servicios de pago al ofrecer una aplicación a usuarios del Espacio Económico Europeo.

## 11. Modelo de datos

| Entidad | Campos principales |
|---|---|
| `norm` | boe_id, title, rank, updated_at |
| `block` | id, norm, boe_block_id, type, title |
| `block_version` | id, block, text, publication_date, in_force_from, in_force_until, amending_norm_id, content_hash |
| `fragment` | id, block_version, text, embedding, tsvector |
| `topic` / `topic_block` | exam, name and the blocks it covers |
| `question` | statement, options, correct_option, explanation, citation, status, model, prompt_version |
| `question_source` | question, block_version |
| `answer` | question, chosen_option, is_correct, time_taken, answered_at |
| `review` | question, interval, next_review_date |
| `exam_call` | announcement_id, agency, title, url, deadline, notified |

Nombres de tablas y columnas en inglés (glosario en `AGENTS.md`).

Estados de una pregunta (`question.status`): `candidate → active → under_review → active | retired`.

## 12. Evaluación

Los umbrales son **propuestas iniciales**; se ajustan tras la primera medición.

| Eval | Qué mide | Cómo | Umbral |
|---|---|---|---|
| Recuperación | Artículo correcto entre los 5 primeros | 50 a 100 preguntas etiquetadas a mano | ≥ 90 % |
| Fidelidad | La respuesta se sostiene en el texto | Juez LLM, con muestra revisada a mano | ≥ 95 % |
| Citas | La cita existe literalmente | Código | 100 % |
| Calidad de pregunta | Una sola correcta, distractores creíbles | Juez LLM y marcas del usuario | ≤ 5 % malas |
| Abstención | No responde fuera del corpus | 20 preguntas trampa | ≥ 90 % |
| Examen real | Nota en exámenes oficiales | Plantilla oficial y ley vigente en la fecha del examen | Línea base |
| Cambios | Detecta las preguntas afectadas | Modificaciones simuladas | 100 % |

- **En cada PR:** citas, cambios y un subconjunto de recuperación, sin depender del LLM cuando sea posible.
- **Cada noche:** la batería completa, guardando modelo, prompt, coste y resultado.

## 13. Requisitos no funcionales

- **Coste:** 0 € en la v1, con control de cuota y reintentos con espera ante errores 429.
- **Latencia:** chat en menos de 8 s en el percentil 95; las preguntas se generan por lotes.
- **Seguridad:** solo responde a tu ID de Telegram; secretos fuera del repositorio; el texto de fuentes externas se trata como datos y nunca como instrucciones.
- **Privacidad:** no enviar datos personales al LLM.
- **Resiliencia:** ingesta idempotente y reanudable; copia diaria de la base de datos.
- **Observabilidad:** trazas por petición con tokens, latencia, fragmentos recuperados y tools llamadas.

## 14. Despliegue

| Opción | Ventajas | Inconvenientes |
|---|---|---|
| Mini PC en casa con Tailscale | Sin cuota de hosting, control total | Depende de tu luz y tu conexión |
| Oracle Always Free (ARM, 2 OCPU y 12 GB) | En la nube | Puede no haber capacidad en tu región; comprobar límites vigentes |

Docker Compose con dos servicios: `app` y `postgres`. El servidor MCP solo accesible por la red privada.

## 15. Plan por fases

| Fase | Entrega | Terminada cuando |
|---|---|---|
| 0. Base | Repo, CI, Compose, conexión con el LLM | Responde un "hola" desplegado |
| 1. Corpus y chat | RF01, RF02 | Recuperación medida sobre 50 preguntas |
| 2. Preguntas | RF03 a RF06 | Test completo desde Telegram |
| 3. Memoria | RF07 | Sesión diaria de repaso |
| 4. Vigilancia | RF08 a RF10 | Un cambio simulado retira las preguntas correctas |
| 5. MCP | RF12, RF13 | Usable desde un cliente externo |
| 6. Extras | RF11, RF14, Spring AI Agent | Según ganas |

El **MVP** son las fases 0, 1 y 2.

### 15.1 Backlog de las fases 0 y 1

1. Crear el proyecto y el pipeline de CI.
2. Levantar PostgreSQL con pgvector y Flyway.
3. Cliente de la API del BOE, con pruebas sobre respuestas guardadas.
4. Parser XML de bloques y versiones.
5. Ingesta idempotente de las tres normas iniciales.
6. Embeddings locales e indexado.
7. Búsqueda exacta, vectorial y textual, con fusión.
8. Chat con citas y abstención.
9. Dataset de 50 preguntas y eval de recuperación.
10. Bot de Telegram restringido a tu usuario.

## 16. Riesgos

| Riesgo | Mitigación |
|---|---|
| Preguntas erróneas que se aprenden como ciertas | Verificador, cita obligatoria y botón de marcar |
| Cuotas gratuitas insuficientes o que cambian | Proveedor intercambiable, generación por lotes y caché |
| Juez LLM con los mismos sesgos que el generador | Modelo distinto y revisión manual de muestras |
| Formato de la API distinto al documentado | Pruebas de contrato y alertas de ingesta |
| Proyecto demasiado grande | No pasar de fase sin usar la anterior |

## 17. Demo para entrevistas

1. Preguntar algo y mostrar la cita.
2. Generar un test y enseñar una pregunta rechazada por el verificador.
3. Simular la modificación de un artículo y ver cómo se retiran solo sus preguntas.
4. Usar el mismo sistema desde un cliente MCP externo.
5. Enseñar el panel de evals y las trazas.

## 18. Decisiones abiertas

- Oposición concreta y su temario.
- Proveedor y modelo de LLM.
- Dónde desplegar.
- Si habrá interfaz web además de Telegram.

## 19. Referencias

- [API de datos abiertos del BOE](https://www.boe.es/datosabiertos/api/api.php?lang=es)
- [API de legislación consolidada (PDF)](https://www.boe.es/datosabiertos/documentos/APIconsolidada.pdf)
- [API de sumarios del BOE (PDF)](https://boe.es/datosabiertos/documentos/APIsumarioBOE.pdf)
- [Preguntas frecuentes del BOE](https://www.boe.es/datosabiertos/faq/boe.php)
- [Spring AI 2.1.0](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) y [2.1.1](https://spring.io/blog/2026/12/18/spring-ai-2-1-1-and-2-0-4-available-now/)
- [Condiciones de la API de Gemini](https://ai.google.dev/gemini-api/terms)
