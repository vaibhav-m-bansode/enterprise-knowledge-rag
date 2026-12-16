# Enterprise Knowledge RAG Platform

A Java 21 and Spring Boot application exploring retrieval-augmented generation (RAG) over uploaded documents. The current codebase includes document-ingestion and question-answering endpoints, Gemini chat and embedding integration, and PostgreSQL with pgvector for vector storage.

> **Status: In development.** This is an actively evolving portfolio project, not a claim of production readiness. Setup, tests, ingestion edge cases, retrieval quality, and end-to-end behaviour should be verified as the implementation progresses.

## What it is intended to do

The application is designed around two main workflows:

1. **Ingest a document** — accept an uploaded file, extract content, prepare it for retrieval, and persist document/vector data.
2. **Ask a question** — retrieve relevant context from the vector store and use a language model to generate an answer.

## Current API surface

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/rag/documents` | Upload a document as multipart form data using the `file` field |
| POST | `/api/v1/rag/ask` | Submit a question as JSON |

Example upload:

```bash
curl -X POST http://localhost:8080/api/v1/rag/documents \
  -F "file=@sample.pdf"
```

Example question (adapt the JSON field to the current AskRequest record):

```bash
curl -X POST http://localhost:8080/api/v1/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"What does the document say about the system?"}'
```

## Architecture direction

```mermaid
flowchart TD
  File[Document upload] --> Ingest[Spring Boot ingestion API]
  Ingest --> Extract[Extraction and document processing]
  Extract --> Embed[Gemini embedding model]
  Embed --> Vector[(PostgreSQL + pgvector)]
  Question[User question] --> Ask[RAG assistant API]
  Ask --> Retrieve[Vector similarity retrieval]
  Vector --> Retrieve
  Retrieve --> LLM[Gemini chat model]
  LLM --> Answer[Answer response]
```

## Technology stack

- Java 21
- Spring Boot 4
- Spring AI
- Google Gemini chat model
- Google Gemini text embeddings
- PostgreSQL and pgvector
- Spring Data JPA
- Flyway database migrations
- Maven
- Docker Compose for local PostgreSQL infrastructure

## Configuration

The application reads its database and model credentials from environment variables.

| Variable | Purpose |
|---|---|
| `DB_HOST` | PostgreSQL host (default: localhost) |
| `DB_PORT` | PostgreSQL port (default: 5433) |
| `DB_NAME` | Database name (default: enterprise_rag) |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |
| `GEMINI_API_KEY` | Gemini API key |

Use `.env.example` as a reference. Never commit real credentials.

## Run locally

1. Install JDK 21 and Docker.
2. Clone the repository:
   ```bash
   git clone https://github.com/vaibhav-m-bansode/enterprise-knowledge-rag.git
   cd enterprise-knowledge-rag
   ```
3. Configure the environment variables.
4. Start the PostgreSQL service defined in Docker Compose.
5. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```
   On Windows, use `mvnw.cmd spring-boot:run`.

Check the current `docker-compose.yaml` and `application.yaml` before running: the configured database port and credentials must agree.

## Engineering focus

- Document ingestion as a distinct application capability.
- Embedding generation and vector persistence.
- Similarity-based retrieval using pgvector.
- Prompting a chat model with retrieved context.
- Database schema evolution with Flyway.
- Configuration through environment variables.

## Roadmap

- [ ] Make a clean local setup reproducible from a fresh clone.
- [ ] Verify application context startup and database migrations.
- [ ] Add unit tests for extraction, chunking, and metadata handling.
- [ ] Add integration tests for upload → embedding → retrieval → answer.
- [ ] Add explicit supported-file and invalid-document behaviour.
- [ ] Add citations linking generated answers to source documents.
- [ ] Measure retrieval relevance and tune chunking/top-k/threshold.
- [ ] Add request examples and a short end-to-end demo.

## Author

**Vaibhav Bansode** · Java backend development

[GitHub profile](https://github.com/vaibhav-m-bansode)
