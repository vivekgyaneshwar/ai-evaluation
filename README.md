# AI Agents bootcamp

## Weather LLM agent

The `agents` application exposes a Gemini-powered weather agent that discovers and
calls the tools provided by `weather_mcp_server` over MCP Server-Sent Events (SSE).
Start the weather MCP server first, then start the agent:

```bash
cd weather_mcp_server
./mvnw spring-boot:run
```

In another terminal, set a Gemini API key and start the agent:

```bash
export GOOGLE_API_KEY=your-api-key
cd agents
./mvnw spring-boot:run
```

Ask for a forecast using a city and country (or latitude and longitude):

```bash
curl --get 'http://localhost:8081/agent/weather' \
  --data-urlencode 'prompt=What is the forecast for Boston, United States?'
```

The agent listens on port `8081`; the MCP server listens on port `8080`. Configure
the MCP SSE URL with `WEATHER_MCP_SERVER_URL` if the server is hosted elsewhere.
The `/agent/search` endpoint uses Gemini's Google Search grounding:

```bash
curl --get 'http://localhost:8081/agent/search' \
  --data-urlencode 'prompt=What are the latest developments in renewable energy?'
```

The existing `/agent/chat` endpoint remains available for the hello-world agent.

## Coordinating specialist agents

The `/agent/core` endpoint is backed by a Google ADK coordinator. It delegates
weather questions to the weather agent and web research questions to the web
search agent, then returns the coordinator's response. Questions that need
both can be handled by consulting both specialists:

```bash
curl --get 'http://localhost:8081/agent/core' \
  --data-urlencode 'prompt=What is the weather in Boston, United States, and what outdoor events are happening there this weekend?'
```

The `/agent/weather` and `/agent/search` endpoints remain available for direct
access to each specialist.

## LLM call audit

The agents app writes one JSON object per line to `./logs/llm-audit.jsonl` by
default. Set `LLM_AUDIT_FILE` to change the path. Each HTTP response includes an
`X-Correlation-ID` header; the same ID groups its ADK agent events, RAG answer,
and embedding calls in the audit file. A valid UUID supplied in that request
header is reused; otherwise, the app generates one.

Records include the operation, actor, model, status, duration, user prompts,
model response text, and relevant context such as retrieved RAG passages and
ADK tool results. Document-embedding input batches are recorded as context;
embedding vectors and API keys are not. Static system instructions are not
stored. Treat the audit file as sensitive data, restrict access, and rotate or
remove it according to your retention requirements. Audit-write errors fail
the request rather than silently dropping records.

## Benefits voice agent

The `agents` application serves a benefits voice assistant at
`http://localhost:8081/`. It answers questions about new-hire benefits,
medical insurance, and employee exit policies using only indexed benefits
documents. Add approved PDFs, Markdown, or text files to
`agents/documents/policies/benefits/`, then ingest or re-ingest documents with
`curl -X POST http://localhost:8081/agent/rag/ingest`. Start Qdrant and the app
with `GOOGLE_API_KEY` set, then open the UI:

```bash
cd agents
export GOOGLE_API_KEY=your-api-key
bash ./mvnw spring-boot:run
```

In another terminal, ingest the documents with
`curl -X POST http://localhost:8081/agent/rag/ingest`. The benefits endpoint
is `/agent/benefits/ask`; answers include source paths and are read aloud.
Microphone input requires browser permission and Web Speech API support (for
example, Chrome or Edge). Typing remains available in other browsers.
The included pan-India onboarding, medical-insurance, and exit documents are
draft templates marked NOT APPROVED, with employer-specific placeholders. They
are for HR/legal review only and do not state actual company benefits or
entitlements. Replace them with approved policies before production use; the
agent is instructed to flag draft sources in its answers.

## Local-document RAG

The `agents` application can index PDF, Markdown, and text files from
`agents/documents` (or `RAG_DOCUMENTS_DIR`) into Qdrant, then answer questions
using retrieved passages and Gemini. LangChain4j AI Services orchestrate
retrieval and response generation; Gemini creates embeddings and Qdrant stores
the vectors. Start a local Qdrant instance:

```mermaid
flowchart TD
  subgraph Ingestion["Document ingestion: POST /agent/rag/ingest"]
    Files["PDF, Markdown, and text files"]
    Extract["Extract text and split into chunks"]
    DocEmbeddings["Gemini document embeddings"]
    Store["QdrantVectorStore replaces source chunks"]
    Collection[("Qdrant collection")]
    Files --> Extract --> DocEmbeddings --> Store --> Collection
  end

  subgraph Question["Question answering"]
    Ask["Question via /agent/rag/ask or /agent/rag/policy/ask"]
    Controller["RagController"]
    Select{"Policy endpoint?"}
    Assistants["LangChain4j AiServices<br/>selects general or policy assistant"]
    Retriever["Custom ContentRetriever"]
    QueryEmbedding["Gemini query embedding"]
    Search["Qdrant top-K search<br/>policy mode filters category=policy"]
    Context["Retrieved chunks with source metadata"]
    Prompt["LangChain4j combines question,<br/>retrieved chunks, and instructions"]
    Chat["Gemini chat model"]
    Answer["Answer and source paths returned"]
    Ask --> Controller --> Select --> Assistants
    Assistants --> Retriever --> QueryEmbedding --> Search
    Collection --> Search
    Search --> Context --> Prompt --> Chat --> Answer
    Assistants --> Prompt
  end
```

Ingestion runs separately from answering. For a question, LangChain4j calls the
custom retriever; Gemini embeddings and the Qdrant REST integration remain
application code.

```bash
docker run --rm -p 6333:6333 -v "$(pwd)/qdrant_storage:/qdrant/storage" qdrant/qdrant
```

Place documents in the configured documents directory. With Qdrant running and
`GOOGLE_API_KEY` set, start the `agents` application, then ingest and query:

```bash
curl -X POST 'http://localhost:8081/agent/rag/ingest'
curl --get 'http://localhost:8081/agent/rag/ask' \
  --data-urlencode 'question=What does the documentation say about ...?'
```

The default Qdrant collection is `agent_documents`; override settings with
`QDRANT_URL`, `QDRANT_COLLECTION`, and `RAG_DOCUMENTS_DIR`.

### Policy document RAG

Place policy PDFs, Markdown, or text files under `agents/documents/policies`.
The policy question endpoint searches policy documents outside the dedicated
benefits subfolder; the benefits voice agent searches only
`agents/documents/policies/benefits/`, and the general RAG endpoint searches all
indexed documents. The included sample policies are fictional examples for
demonstrating retrieval, not official company policies or legal advice.

After adding or changing policy documents, ingest again and ask a policy
question:

```bash
curl -X POST 'http://localhost:8081/agent/rag/ingest'
curl --get 'http://localhost:8081/agent/rag/policy/ask' \
  --data-urlencode 'question=How soon must a suspected security incident be reported?'
```
