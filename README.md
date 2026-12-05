# Ticket Summary Demo

A small demo that turns a fictional support ticket into a short handoff summary. Spring Boot serves the form and validates the request, then calls a Python service over HTTP. Python handles summarization and returns the result with a label identifying the mode.

## Run locally

Requires Java 17 or newer, Maven, and Python 3.10 or newer. Run these commands from the repository root in separate terminals.

**Terminal 1 · Python summarizer**

```powershell
python python/service.py
```

**Terminal 2 · Spring Boot**

```powershell
mvn -f spring/pom.xml spring-boot:run
```

Open [localhost:8080](http://localhost:8080) and click **Summarize ticket**. The default mode selects the first two sentences and caps the result at 280 characters. It runs without an API key.

You can also call the same endpoint from PowerShell.

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/summaries `
    -ContentType 'application/json' -InFile examples/ticket.json
```

Expected response in local mode:

```json
{
  "summary": "The sample inventory app shows a blank page when users open Reports. Refreshing the page and trying another browser produced the same result.",
  "mode": "local"
}
```

## Try Grok

Stop the Python service and set both environment variables in its terminal, then restart it. Use a model ID available to your xAI API account.

```powershell
$env:XAI_API_KEY = 'your-api-key'
$env:XAI_MODEL = 'your-grok-model-id'
python python/service.py
```

This mode sends the ticket text to the [xAI Responses API](https://docs.grok.com/developers/rest-api-reference/inference/responses). Use fictional ticket text. The Python process reads the key from its environment and the browser receives only the summary and mode.

## API

| Service | Endpoint | Responsibility |
| --- | --- | --- |
| Spring Boot | `POST /api/summaries` | Validates the description and forwards it to Python |
| Python | `POST /summaries` | Returns the summary and mode as JSON |

Both endpoints accept a JSON object with a `description` string containing 1–2,000 characters. A blank description produces HTTP 400. A downstream failure produces HTTP 502 at the Spring endpoint. Both services bind to loopback for local development.
