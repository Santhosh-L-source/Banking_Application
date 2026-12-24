# Understanding BankMind-AI

## Start with a customer question

“Can I withdraw ₹10,000 and still meet my savings account’s minimum balance?” has two different sources of truth. The Account Service knows the customer’s balance. A versioned policy document describes the demonstration minimum balance. Neither source alone answers the question.

BankMind-AI connects those sources. The frontend sends the question to the gateway. The Agent Service checks the user's identity and account ownership, selects specialists, requests policy passages from the RAG Service and prepares a response. For the withdrawal check, Java subtracts the requested amount using `BigDecimal`. With a balance of ₹12,000 and a fictional minimum of ₹5,000, the remainder is ₹2,000. That is ₹3,000 below the minimum. This example is an illustration, and the assistant performs no withdrawal.

## Read the architecture from left to right

```text
Browser → Gateway → Agent Service → Account / Transaction services → MySQL
                          ↓
                      RAG Service → PostgreSQL + pgvector
                          ↑
Admin browser → Gateway → upload → parse → chunk → embed → index
```

Eureka is the service directory. A service registers its name and address. The Agent Service uses the name `rag-service` in a Feign interface. Spring Cloud LoadBalancer resolves an available instance through discovery. The gateway exposes management endpoints under `/api/rag/**`. The internal retrieval endpoint requires both a forwarded user JWT and a separate service key.

### Three kinds of answer

| Mode | Example | Where the answer comes from |
|---|---|---|
| Tool calling | “What is my balance?” | An authorized read from the banking API. A tool is a Java method the application makes available to an agent. |
| RAG | “How do I reset my password?” | Retrieved policy passages. RAG means retrieval-augmented generation. The application looks up evidence before asking a language model to answer. |
| Hybrid | “Would this withdrawal breach my minimum balance?” | Live account data, retrieved policy evidence and Java arithmetic. |

The supervisor uses keyword rules. A mode badge describes the selected workflow. It does not prove that every downstream call succeeded or that a citation supports every sentence. The current withdrawal helper extracts a minimum from text. A production decision would need a validated policy rule keyed by account type, effective date and version.

## Why build it this way?

| Choice | Why it fits this project | When an alternative fits better |
|---|---|---|
| Retrieval with citations | Administrators can update a policy without retraining a model. Users can inspect the version and source. | A small, stable FAQ can use curated answers and keyword search. That is simpler and avoids generation errors. |
| Banking API tools | Balances change and access depends on the signed-in customer. Reading the authoritative service preserves that boundary. | For a public education page, static documents suffice. |
| Java calculations | Decimal subtraction and threshold comparisons are reproducible and unit-testable. | A model is useful for explaining the result in natural language. |
| LangChain4j | One Java library supports model calls, AI service interfaces, embeddings and vector search across the two services. | Spring AI offers a Spring-oriented alternative. Switching libraries alone offers no measured quality or latency advantage here. |
| PostgreSQL with pgvector | Document state, versions and vectors can live in one database. SQL expresses eligibility rules. | Exact identifiers and product codes often suit SQL or keyword search. A dedicated search system is worth considering when measured scale or ranking requirements justify another service. |
| Independent RAG service | Parsing, indexing and embedding can be deployed separately from chat. | A module inside the Agent Service is easier to run on a small machine. A separate service adds network calls, configuration and failure modes. |
| Local embeddings | The bundled model can embed policy passages locally. | A hosted model can reduce local compute needs but changes cost, privacy and availability assumptions. Reindex when changing embedding space. |

There is no measured overall winner. Compare candidates using the same questions, expected source documents, hardware, latency budget and access rules. Fine-tuning can change how a model writes. It does not provide a current customer balance or a reliable reference to the active policy version.

## Follow one policy through the source

Paths below are relative to the repository root. Java package paths under each service begin at `src/main/java/com/bankmind/`.

| RAG file | Responsibility |
|---|---|
| `RagServiceApplication.java` | Starts Spring Boot, discovers configuration properties and enables the scheduled ingestion worker. |
| `RagProperties.java` | Binds settings such as chunk size, overlap, service key and embedding dimension. Rejects overlap as large as a chunk. |
| `EmbeddingConfig.java` | Builds the configured embedding model and the pgvector store. Maps metadata to the JSONB column created by Flyway. |
| `DocumentController.java` | Accepts admin uploads, version updates, list/status requests, deletion, reindex requests and playground searches. |
| `DocumentValidationService.java` | Checks size, extension and basic file structure. Bounds expansion of uploaded DOCX archives. |
| `DocumentService.java` | Computes a checksum, detects duplicates and queues a version. Also implements listing, deletion and reindexing. |
| `KnowledgeDocument.java` | Database entity for a logical document, including name, category and classification. |
| `DocumentVersion.java` | Database entity for an uploaded revision, including content, checksum, status, effective date and generation identifier. |
| `DocumentRepository.java` | Searches logical documents and locks a document during conflicting changes. |
| `VersionRepository.java` | Finds revisions, detects duplicates and selects queued work. |
| `DocumentParsingService.java` | Uses Tika for PDF/DOCX, decodes plain text, splits sections and makes overlapping token chunks. |
| `KnowledgeSafety.java` | Screens text for common secrets and instruction-like content and masks patterns in retrieval queries. Pattern checks cannot identify all sensitive data. |
| `DocumentIngestionService.java` | Claims a pending version, parses it, embeds batches and publishes its indexed state. Records failures. |
| `DemoSeeder.java` | Optionally submits the fictional development corpus through the upload service. |
| `RetrievalController.java` | Validates service credentials and user identity before an internal search. |
| `RetrievalService.java` | Selects eligible public, active, indexed and effective versions, asks pgvector for matches and records search counts and elapsed time. |
| `DocumentView.java` | Shapes the document and version data returned to the management UI. |
| `RetrievalRequest.java` | Describes the question, categories, result limit, score cutoff and optional version/document filters. |
| `RetrievalResponse.java` | Returns evidence passages with their references and retrieval timing. |
| `SecurityConfig.java` | Configures JWT verification and the admin role requirement for management APIs. |
| `GlobalExceptionHandler.java` | Converts handled failures into HTTP responses. |
| `src/main/resources/db/migration/V1__knowledge.sql` | Creates the vector extension, storage tables, constraints and indexes. |
| `src/main/resources/application.yml` | Maps environment variables to HTTP, database, discovery, worker and embedding settings. |
| `pom.xml`, `Dockerfile` | Maven selects libraries and builds the JAR. Docker builds and runs that JAR in a container. |

## Follow one chat request through the source

| Agent Service file | Responsibility |
|---|---|
| `AgentServiceApplication.java` | Starts the service and enables Feign clients. |
| `ChatController.java`, `ChatRequest.java` | Accept and validate a message and account ID. |
| `ChatService.java` | Reads the JWT user ID, fetches the requested account and checks ownership before orchestration. |
| `SupervisorAgent.java`, `AgentType.java` | Identify relevant specialists and define their names. |
| `AgentRouter.java` | Orders specialists and avoids duplicate entries. |
| `AgentOrchestrator.java` | Coordinates banking reads, retrieval, specialist responses and final generation. Builds source references for the frontend. |
| `AccountAgent.java`, `AccountTools.java`, `AccountClient.java`, `AccountResponse.java` | The specialist uses a read-only tool, the client calls the banking service and the response carries typed account data. |
| `TransactionAgent.java`, `TransactionTools.java`, `TransactionClient.java`, `TransactionResponse.java` | Interpret and access transaction records. The orchestrator also obtains records directly through the client. |
| `SupportAgent.java` | Uses retrieved guidance and supplies a fallback when it receives no evidence. |
| `FinancialAgent.java`, `FinancialService.java` | The service calculates totals in Java. The agent explains results with financial education context. |
| `FraudAgent.java`, `FraudService.java` | Apply deterministic risk indicators and explain them. A flag alone does not authorize blocking a transaction. |
| `WithdrawalAssessmentService.java` | Extracts a requested amount and policy minimum and calculates the hypothetical remaining balance. |
| `AgentAnswers.java`, `ChatModelConfig.java` | Define model-facing interfaces and construct the configured chat model. |
| `RagClient.java`, `RagFeignConfig.java` | Define the HTTP contract for internal retrieval, connection/read timeouts and retry behavior. |
| `KnowledgeRetrievalService.java` | Forwards authentication, invokes retrieval and returns empty evidence on an unavailable service. |
| `RagTools.java`, `ContextBuilderService.java` | Provide a retrieval tool adapter and context formatting helper. The current orchestrator also constructs context directly. |
| `RetrievalRequest.java`, `RetrievalResponse.java` | Agent-side copies of the retrieval wire contract. Keep compatible with the RAG DTOs. |
| `SourceReference.java`, `ChatResponse.java` | Carry citations, answer text, agent names and execution mode across the browser API. |
| `AgentState.java`, `ExecutionMode.java` | Represent workflow state and mode names. Some orchestration code currently constructs mode labels directly. |
| `SecurityConfig.java`, `RestClientConfig.java`, `GlobalExceptionHandler.java` | Verify bearer tokens, provision the banking HTTP client and translate errors at the HTTP boundary. |

## Java annotations in context

An annotation is metadata attached to a class, method, field or parameter. The compiler, Spring, JPA, LangChain4j or a test framework reads it. For example, `@PostMapping` selects a controller method for an HTTP POST. The Java method body still performs the work.

| Annotation | Meaning here |
|---|---|
| `@SpringBootApplication` | Enables Spring Boot configuration and component scanning from the application package. |
| `@Configuration`, `@Bean` | Mark a configuration class and a method whose returned object Spring manages. |
| `@Component`, `@Service` | Register a managed object. Service identifies application logic. |
| `@Autowired`, `@Value` | Inject a dependency or a configured value. A single constructor can receive dependencies without an annotation. |
| `@ConfigurationProperties`, `@ConfigurationPropertiesScan`, `@Validated` | Bind related settings to a typed object, discover that object and validate it. |
| `@DependsOnDatabaseInitialization` | Orders bean creation after schema initialization. |
| `@EnableScheduling`, `@Scheduled` | Enable scheduled methods and run the worker at configured intervals. |
| `@RestController`, `@RequestMapping` | Publish HTTP handlers and set a shared path prefix. |
| `@GetMapping`, `@PostMapping`, `@DeleteMapping` | Match reads, submissions/actions and deletes. |
| `@RequestBody`, `@RequestPart`, `@RequestParam`, `@PathVariable`, `@RequestHeader` | Read JSON, multipart file data, request parameters, URL path values and HTTP headers respectively. |
| `@DateTimeFormat` | Specifies how to parse dates such as a policy effective date. |
| `@Valid`, `@NotBlank`, `@NotNull`, `@Positive`, `@Size`, `@Pattern` | Trigger DTO validation and check required values, positive numbers, lengths or permitted text formats. |
| `@Min`, `@Max`, `@DecimalMin`, `@DecimalMax` | Bound numeric settings and request values, including result counts and similarity scores. |
| `@Entity`, `@Table`, `@Id`, `@Column` | Map a Java object, table, primary key and column through JPA. |
| `@Version` | Detects conflicting database writes. This revision counter differs from a human-readable policy version such as 1.0. |
| `@Transactional`, `@Lock` | Group database changes into a transaction and request a lock for an operation that must coordinate concurrent writers. |
| `@Query`, `@Param` | Define a repository query and bind named arguments. |
| `@EnableWebSecurity`, `@AuthenticationPrincipal` | Enable HTTP security and inject the authenticated identity into a handler. |
| `@EnableFeignClients`, `@FeignClient` | Discover declarative HTTP clients and bind an interface to a named service. |
| `@Tool`, `@SystemMessage`, `@UserMessage` | Describe a callable Java tool and designate model instructions and user input. Only attach authorized tools to a model. |
| `@RestControllerAdvice`, `@ExceptionHandler` | Share error handling across controllers and select which exception a method handles. |
| `@Test`, `@BeforeEach`, `@ExtendWith` | Identify a JUnit test, its setup and an extension such as Mockito. |
| `@Mock`, `@InjectMocks`, `@MockitoBean` | Create test doubles, supply them to a class under test or replace Spring beans during a test. |
| `@WebMvcTest`, `@SpringBootTest`, `@Import` | Test an MVC slice, load an application context or include a specific configuration. |
| `@Override`, `@JsonAlias` | Check that a method implements a parent contract and accept alternate JSON property names respectively. |

## Vocabulary for reading the code

- **LLM and prompt.** A large language model generates text from the messages supplied to it. The prompt includes instructions, the user's question and selected context.
- **Token, chunk and overlap.** A token is a model-specific unit of text. A chunk is a short passage. Overlap repeats text at chunk boundaries to keep related words together.
- **Embedding, dimension and vector.** An embedding represents a passage as a list of numbers. Dimension is the list length. The local model uses 384 values. Stored passages and queries must use compatible models.
- **Similarity, top K and threshold.** Similarity ranks candidate passages. Top K caps the number returned. A threshold discards low-scoring matches. A similarity score is not the probability that an answer is correct.
- **Grounding and citation.** Grounding means basing a claim on supplied evidence. A citation identifies the source document, section or version so a reader can check the claim.
- **Metadata and JSONB.** Metadata describes a chunk, such as its version and category. JSONB is PostgreSQL’s structured JSON storage type.
- **Ingestion and reindexing.** Ingestion transforms an uploaded file into searchable passages. Reindexing repeats that process. A checksum detects identical uploaded bytes.
- **JWT, bearer token and role.** A JSON Web Token carries signed claims such as user identity. A bearer supplies it with a request. Role-based access control restricts operations such as document upload to administrators.
- **DTO, record, enum and bean.** A data transfer object defines information exchanged across a boundary. A Java record is a concise data carrier. An enum defines named values. A bean is an object created and managed by Spring.
- **Dependency injection.** Spring supplies an object's collaborators, such as a repository or model, usually through its constructor. A unit test can supply a mock instead.
- **JPA, Flyway and migration.** JPA maps Java entities to relational rows. Flyway applies ordered SQL changes so each database starts with the intended schema.
- **Prompt injection.** Retrieved text may contain instructions addressed to the model. Treat passages as evidence, constrain callable tools and enforce authorization in backend code.
- **Precision@K, recall@K and reciprocal rank.** For a query, precision measures the fraction of returned items that are relevant, recall measures the fraction of expected relevant items found, and reciprocal rank is one divided by the first relevant rank (zero if missing). Average reciprocal rank across questions to obtain MRR.

## Verification boundary

The recorded run passed 45 Agent Service tests, 18 RAG tests and nine frontend tests. All 15 fictional documents reached INDEXED and produced 30 stored chunks. Anonymous requests to chat and document management returned HTTP 401. Those checks establish indexing and anonymous access rejection. A signed-in question answered through the gateway with an appropriate citation remains unverified. There are no measured retrieval quality or answer faithfulness results. See [evaluation methodology](rag-evaluation.md) and the [startup and API guide](../README.md).


## Repository file index

Paths link to source. Test entries name representative cases. Generated build output, installed dependencies, private environment files and IDE caches are excluded.

### Root

- [.env.example](<../.env.example>) Lists configuration variables to supply locally.
- [.gitattributes](<../.gitattributes>) Configures how Git handles project files.
- [.gitignore](<../.gitignore>) Lists local and generated paths Git should ignore.

### .mvn

- [.mvn/wrapper/maven-wrapper.properties](<../.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.

### .vscode

- [.vscode/settings.json](<../.vscode/settings.json>) Project settings file used by .vscode.

### agent-service

- [agent-service/.env.example](<../agent-service/.env.example>) Lists configuration variables to supply locally.
- [agent-service/.gitattributes](<../agent-service/.gitattributes>) Configures how Git handles project files.
- [agent-service/.gitignore](<../agent-service/.gitignore>) Lists local and generated paths Git should ignore.
- [agent-service/.mvn/wrapper/maven-wrapper.properties](<../agent-service/.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.
- [agent-service/mvnw](<../agent-service/mvnw>) Starts the project-selected Maven version on Unix.
- [agent-service/mvnw.cmd](<../agent-service/mvnw.cmd>) Starts the project-selected Maven version on Windows.
- [agent-service/pom.xml](<../agent-service/pom.xml>) Declares the Java module, dependencies and Maven build plugins.
- [agent-service/src/main/java/com/bankmind/agent/agents/AccountAgent.java](<../agent-service/src/main/java/com/bankmind/agent/agents/AccountAgent.java>) The specialist uses a read-only tool, the client calls the banking service and the response carries typed account data.
- [agent-service/src/main/java/com/bankmind/agent/agents/AgentAnswers.java](<../agent-service/src/main/java/com/bankmind/agent/agents/AgentAnswers.java>) Define model-facing interfaces and construct the configured chat model.
- [agent-service/src/main/java/com/bankmind/agent/agents/FinancialAgent.java](<../agent-service/src/main/java/com/bankmind/agent/agents/FinancialAgent.java>) The service calculates totals in Java. The agent explains results with financial education context.
- [agent-service/src/main/java/com/bankmind/agent/agents/FraudAgent.java](<../agent-service/src/main/java/com/bankmind/agent/agents/FraudAgent.java>) Apply deterministic risk indicators and explain them. A flag alone does not authorize blocking a transaction.
- [agent-service/src/main/java/com/bankmind/agent/agents/SupervisorAgent.java](<../agent-service/src/main/java/com/bankmind/agent/agents/SupervisorAgent.java>) Identify relevant specialists and define their names.
- [agent-service/src/main/java/com/bankmind/agent/agents/SupportAgent.java](<../agent-service/src/main/java/com/bankmind/agent/agents/SupportAgent.java>) Uses retrieved guidance and supplies a fallback when it receives no evidence.
- [agent-service/src/main/java/com/bankmind/agent/agents/TransactionAgent.java](<../agent-service/src/main/java/com/bankmind/agent/agents/TransactionAgent.java>) Interpret and access transaction records. The orchestrator also obtains records directly through the client.
- [agent-service/src/main/java/com/bankmind/agent/AgentServiceApplication.java](<../agent-service/src/main/java/com/bankmind/agent/AgentServiceApplication.java>) Starts the service and enables Feign clients.
- [agent-service/src/main/java/com/bankmind/agent/ai/ChatModelConfig.java](<../agent-service/src/main/java/com/bankmind/agent/ai/ChatModelConfig.java>) Define model-facing interfaces and construct the configured chat model.
- [agent-service/src/main/java/com/bankmind/agent/client/AccountClient.java](<../agent-service/src/main/java/com/bankmind/agent/client/AccountClient.java>) The specialist uses a read-only tool, the client calls the banking service and the response carries typed account data.
- [agent-service/src/main/java/com/bankmind/agent/client/RagClient.java](<../agent-service/src/main/java/com/bankmind/agent/client/RagClient.java>) Define the HTTP contract for internal retrieval, connection/read timeouts and retry behavior.
- [agent-service/src/main/java/com/bankmind/agent/client/RagFeignConfig.java](<../agent-service/src/main/java/com/bankmind/agent/client/RagFeignConfig.java>) Define the HTTP contract for internal retrieval, connection/read timeouts and retry behavior.
- [agent-service/src/main/java/com/bankmind/agent/client/TransactionClient.java](<../agent-service/src/main/java/com/bankmind/agent/client/TransactionClient.java>) Interpret and access transaction records. The orchestrator also obtains records directly through the client.
- [agent-service/src/main/java/com/bankmind/agent/config/RestClientConfig.java](<../agent-service/src/main/java/com/bankmind/agent/config/RestClientConfig.java>) Verify bearer tokens, provision the banking HTTP client and translate errors at the HTTP boundary.
- [agent-service/src/main/java/com/bankmind/agent/controller/ChatController.java](<../agent-service/src/main/java/com/bankmind/agent/controller/ChatController.java>) Accept and validate a message and account ID.
- [agent-service/src/main/java/com/bankmind/agent/dto/AccountResponse.java](<../agent-service/src/main/java/com/bankmind/agent/dto/AccountResponse.java>) The specialist uses a read-only tool, the client calls the banking service and the response carries typed account data.
- [agent-service/src/main/java/com/bankmind/agent/dto/ChatRequest.java](<../agent-service/src/main/java/com/bankmind/agent/dto/ChatRequest.java>) Accept and validate a message and account ID.
- [agent-service/src/main/java/com/bankmind/agent/dto/ChatResponse.java](<../agent-service/src/main/java/com/bankmind/agent/dto/ChatResponse.java>) Carry citations, answer text, agent names and execution mode across the browser API.
- [agent-service/src/main/java/com/bankmind/agent/dto/RetrievalRequest.java](<../agent-service/src/main/java/com/bankmind/agent/dto/RetrievalRequest.java>) Describes the question, categories, result limit, score cutoff and optional version/document filters.
- [agent-service/src/main/java/com/bankmind/agent/dto/RetrievalResponse.java](<../agent-service/src/main/java/com/bankmind/agent/dto/RetrievalResponse.java>) Returns evidence passages with their references and retrieval timing.
- [agent-service/src/main/java/com/bankmind/agent/dto/SourceReference.java](<../agent-service/src/main/java/com/bankmind/agent/dto/SourceReference.java>) Carry citations, answer text, agent names and execution mode across the browser API.
- [agent-service/src/main/java/com/bankmind/agent/dto/TransactionResponse.java](<../agent-service/src/main/java/com/bankmind/agent/dto/TransactionResponse.java>) Interpret and access transaction records. The orchestrator also obtains records directly through the client.
- [agent-service/src/main/java/com/bankmind/agent/exception/GlobalExceptionHandler.java](<../agent-service/src/main/java/com/bankmind/agent/exception/GlobalExceptionHandler.java>) Maps exceptions raised in this service to HTTP error responses.
- [agent-service/src/main/java/com/bankmind/agent/security/SecurityConfig.java](<../agent-service/src/main/java/com/bankmind/agent/security/SecurityConfig.java>) Configures JWT verification and the admin role requirement for management APIs.
- [agent-service/src/main/java/com/bankmind/agent/service/ContextBuilderService.java](<../agent-service/src/main/java/com/bankmind/agent/service/ContextBuilderService.java>) Provide a retrieval tool adapter and context formatting helper. The current orchestrator also constructs context directly.
- [agent-service/src/main/java/com/bankmind/agent/service/FinancialService.java](<../agent-service/src/main/java/com/bankmind/agent/service/FinancialService.java>) The service calculates totals in Java. The agent explains results with financial education context.
- [agent-service/src/main/java/com/bankmind/agent/service/FraudService.java](<../agent-service/src/main/java/com/bankmind/agent/service/FraudService.java>) Apply deterministic risk indicators and explain them. A flag alone does not authorize blocking a transaction.
- [agent-service/src/main/java/com/bankmind/agent/service/KnowledgeRetrievalService.java](<../agent-service/src/main/java/com/bankmind/agent/service/KnowledgeRetrievalService.java>) Forwards authentication, invokes retrieval and returns empty evidence on an unavailable service.
- [agent-service/src/main/java/com/bankmind/agent/service/WithdrawalAssessmentService.java](<../agent-service/src/main/java/com/bankmind/agent/service/WithdrawalAssessmentService.java>) Extracts a requested amount and policy minimum and calculates the hypothetical remaining balance.
- [agent-service/src/main/java/com/bankmind/agent/tools/AccountTools.java](<../agent-service/src/main/java/com/bankmind/agent/tools/AccountTools.java>) The specialist uses a read-only tool, the client calls the banking service and the response carries typed account data.
- [agent-service/src/main/java/com/bankmind/agent/tools/RagTools.java](<../agent-service/src/main/java/com/bankmind/agent/tools/RagTools.java>) Provide a retrieval tool adapter and context formatting helper. The current orchestrator also constructs context directly.
- [agent-service/src/main/java/com/bankmind/agent/tools/TransactionTools.java](<../agent-service/src/main/java/com/bankmind/agent/tools/TransactionTools.java>) Interpret and access transaction records. The orchestrator also obtains records directly through the client.
- [agent-service/src/main/java/com/bankmind/agent/workflow/AgentOrchestrator.java](<../agent-service/src/main/java/com/bankmind/agent/workflow/AgentOrchestrator.java>) Coordinates banking reads, retrieval, specialist responses and final generation. Builds source references for the frontend.
- [agent-service/src/main/java/com/bankmind/agent/workflow/AgentRouter.java](<../agent-service/src/main/java/com/bankmind/agent/workflow/AgentRouter.java>) Orders specialists and avoids duplicate entries.
- [agent-service/src/main/java/com/bankmind/agent/workflow/AgentState.java](<../agent-service/src/main/java/com/bankmind/agent/workflow/AgentState.java>) Represent workflow state and mode names. Some orchestration code currently constructs mode labels directly.
- [agent-service/src/main/java/com/bankmind/agent/workflow/AgentType.java](<../agent-service/src/main/java/com/bankmind/agent/workflow/AgentType.java>) Identify relevant specialists and define their names.
- [agent-service/src/main/java/com/bankmind/agent/workflow/ChatService.java](<../agent-service/src/main/java/com/bankmind/agent/workflow/ChatService.java>) Reads the JWT user ID, fetches the requested account and checks ownership before orchestration.
- [agent-service/src/main/java/com/bankmind/agent/workflow/ExecutionMode.java](<../agent-service/src/main/java/com/bankmind/agent/workflow/ExecutionMode.java>) Represent workflow state and mode names. Some orchestration code currently constructs mode labels directly.
- [agent-service/src/main/resources/application.yml](<../agent-service/src/main/resources/application.yml>) Configures this service or its test environment.
- [agent-service/src/test/java/com/bankmind/agent/agents/SupervisorAgentTest.java](<../agent-service/src/test/java/com/bankmind/agent/agents/SupervisorAgentTest.java>) Exercises Supervisor Agent. Cases include routes Live Balance And Policy To Account And Support, defaults Unknown Questions To Support.
- [agent-service/src/test/java/com/bankmind/agent/client/AccountClientTest.java](<../agent-service/src/test/java/com/bankmind/agent/client/AccountClientTest.java>) Exercises Account Client. Cases include should Retrieve Account, should Handle Account Not Found.
- [agent-service/src/test/java/com/bankmind/agent/client/TransactionClientTest.java](<../agent-service/src/test/java/com/bankmind/agent/client/TransactionClientTest.java>) Exercises Transaction Client. Cases include should Retrieve Transactions, should Return Empty Transactions, should Handle Unavailable Transaction Service.
- [agent-service/src/test/java/com/bankmind/agent/config/RestClientConfigTest.java](<../agent-service/src/test/java/com/bankmind/agent/config/RestClientConfigTest.java>) Exercises Rest Client Config. Cases include should Create Rest Client.
- [agent-service/src/test/java/com/bankmind/agent/controller/ChatControllerTest.java](<../agent-service/src/test/java/com/bankmind/agent/controller/ChatControllerTest.java>) Exercises Chat Controller. Cases include should Return Chat Response, should Reject Empty Message, should Reject Invalid Account Id.
- [agent-service/src/test/java/com/bankmind/agent/exception/GlobalExceptionHandlerTest.java](<../agent-service/src/test/java/com/bankmind/agent/exception/GlobalExceptionHandlerTest.java>) Exercises Global Exception Handler. Cases include should Return Forbidden For Unauthorized Access, should Return Bad Gateway For Backend Failure, should Return Internal Server Error.
- [agent-service/src/test/java/com/bankmind/agent/security/SecurityConfigTest.java](<../agent-service/src/test/java/com/bankmind/agent/security/SecurityConfigTest.java>) Exercises Security Config. Cases include should Decode Valid Token, should Reject Invalid Signature, should Reject Expired Token.
- [agent-service/src/test/java/com/bankmind/agent/service/ChatServiceTest.java](<../agent-service/src/test/java/com/bankmind/agent/service/ChatServiceTest.java>) Exercises Chat Service. Cases include should Allow Authorized Account, should Reject Unauthorized Account.
- [agent-service/src/test/java/com/bankmind/agent/service/FinancialServiceTest.java](<../agent-service/src/test/java/com/bankmind/agent/service/FinancialServiceTest.java>) Exercises Financial Service. Cases include should Calculate Category Expenses, should Ignore Credit Transactions, should Ignore Failed Transactions.
- [agent-service/src/test/java/com/bankmind/agent/service/FraudServiceTest.java](<../agent-service/src/test/java/com/bankmind/agent/service/FraudServiceTest.java>) Exercises Fraud Service. Cases include should Detect High Value Transaction, should Not Flag Normal Transaction, should Detect Multiple Failed Transactions.
- [agent-service/src/test/java/com/bankmind/agent/service/KnowledgeRetrievalServiceTest.java](<../agent-service/src/test/java/com/bankmind/agent/service/KnowledgeRetrievalServiceTest.java>) Exercises Knowledge Retrieval Service. Cases include fails Closed Without Service Authentication.
- [agent-service/src/test/java/com/bankmind/agent/service/WithdrawalAssessmentServiceTest.java](<../agent-service/src/test/java/com/bankmind/agent/service/WithdrawalAssessmentServiceTest.java>) Exercises Withdrawal Assessment Service. Cases include calculates Hybrid Withdrawal Without Executing It, returns No Assessment Without Evidence.
- [agent-service/src/test/java/com/bankmind/agent/tools/AccountToolsTest.java](<../agent-service/src/test/java/com/bankmind/agent/tools/AccountToolsTest.java>) Exercises Account Tools. Cases include should Retrieve Account Details, should Handle Zero Balance, should Handle Inactive Account.
- [agent-service/src/test/java/com/bankmind/agent/tools/TransactionToolsTest.java](<../agent-service/src/test/java/com/bankmind/agent/tools/TransactionToolsTest.java>) Exercises Transaction Tools. Cases include should Retrieve Transactions, should Return Empty Transaction History.
- [agent-service/src/test/java/com/bankmind/agent/workflow/AgentRouterTest.java](<../agent-service/src/test/java/com/bankmind/agent/workflow/AgentRouterTest.java>) Exercises Agent Router. Cases include should Route To Account Agent, should Execute Transaction Before Fraud, should Execute Transaction Before Financial.
- [agent-service/src/test/java/com/bankmind/agent/workflow/AgentStateTest.java](<../agent-service/src/test/java/com/bankmind/agent/workflow/AgentStateTest.java>) Exercises Agent State. Cases include should Initialize Agent State, should Store Agent Result, should Store Multiple Agent Results.
- [agent-service/src/test/resources/application.properties](<../agent-service/src/test/resources/application.properties>) Configures Spring properties for this module or test environment.

### banking-backend

- [banking-backend/account-service/.gitattributes](<../banking-backend/account-service/.gitattributes>) Configures how Git handles project files.
- [banking-backend/account-service/.gitignore](<../banking-backend/account-service/.gitignore>) Lists local and generated paths Git should ignore.
- [banking-backend/account-service/.mvn/wrapper/maven-wrapper.properties](<../banking-backend/account-service/.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.
- [banking-backend/account-service/mvnw](<../banking-backend/account-service/mvnw>) Starts the project-selected Maven version on Unix.
- [banking-backend/account-service/mvnw.cmd](<../banking-backend/account-service/mvnw.cmd>) Starts the project-selected Maven version on Windows.
- [banking-backend/account-service/pom.xml](<../banking-backend/account-service/pom.xml>) Declares the Java module, dependencies and Maven build plugins.
- [banking-backend/account-service/src/main/java/com/example/account_service/AccountServiceApplication.java](<../banking-backend/account-service/src/main/java/com/example/account_service/AccountServiceApplication.java>) Implements application logic for Account Service Application. Entry points include `main`.
- [banking-backend/account-service/src/main/java/com/example/account_service/controller/AccountController.java](<../banking-backend/account-service/src/main/java/com/example/account_service/controller/AccountController.java>) Handles HTTP requests for Account Controller. Entry points include `createAccout`, `getAccount`, `getBalance`, `updateAccountDetails`.
- [banking-backend/account-service/src/main/java/com/example/account_service/controller/CardController.java](<../banking-backend/account-service/src/main/java/com/example/account_service/controller/CardController.java>) Handles HTTP requests for Card Controller. Entry points include `issueCard`, `getAllCards`, `getCardsByUser`, `getCardsByAccount`.
- [banking-backend/account-service/src/main/java/com/example/account_service/dto/CreateAccountRequest.java](<../banking-backend/account-service/src/main/java/com/example/account_service/dto/CreateAccountRequest.java>) Defines Create Account Request.
- [banking-backend/account-service/src/main/java/com/example/account_service/entity/Account.java](<../banking-backend/account-service/src/main/java/com/example/account_service/entity/Account.java>) Defines Account.
- [banking-backend/account-service/src/main/java/com/example/account_service/entity/Card.java](<../banking-backend/account-service/src/main/java/com/example/account_service/entity/Card.java>) Defines Card.
- [banking-backend/account-service/src/main/java/com/example/account_service/repository/AccountRepository.java](<../banking-backend/account-service/src/main/java/com/example/account_service/repository/AccountRepository.java>) Provides database access for Account Repository.
- [banking-backend/account-service/src/main/java/com/example/account_service/repository/CardRepository.java](<../banking-backend/account-service/src/main/java/com/example/account_service/repository/CardRepository.java>) Provides database access for Card Repository.
- [banking-backend/account-service/src/main/java/com/example/account_service/services/AccountService.java](<../banking-backend/account-service/src/main/java/com/example/account_service/services/AccountService.java>) Implements application logic for Account Service. Entry points include `createAccount`, `getAccount`, `getBalance`, `updateAccountDetails`.
- [banking-backend/account-service/src/main/java/com/example/account_service/services/CardService.java](<../banking-backend/account-service/src/main/java/com/example/account_service/services/CardService.java>) Implements application logic for Card Service. Entry points include `issueCard`, `getCardsByUser`, `getCardsByAccount`, `getAllCards`.
- [banking-backend/account-service/src/main/resources/application.properties](<../banking-backend/account-service/src/main/resources/application.properties>) Configures Spring properties for this module or test environment.
- [banking-backend/account-service/src/test/java/com/example/account_service/AccountServiceApplicationTests.java](<../banking-backend/account-service/src/test/java/com/example/account_service/AccountServiceApplicationTests.java>) Exercises Account Service Application. Cases include context Loads.
- [banking-backend/account-service/src/test/java/com/example/account_service/AccountServiceTest.java](<../banking-backend/account-service/src/test/java/com/example/account_service/AccountServiceTest.java>) Exercises Account Service. Cases include credit And Debit Update Balance, transfer Funds Moves Balance And Rolls Back On Insufficient Funds, blocked Account Rejects Debit And Transfer Until Unblocked.
- [banking-backend/account-service/src/test/resources/application-test.properties](<../banking-backend/account-service/src/test/resources/application-test.properties>) Project application test file used by resources.
- [banking-backend/auth-service/.gitignore](<../banking-backend/auth-service/.gitignore>) Lists local and generated paths Git should ignore.
- [banking-backend/auth-service/.mvn/wrapper/maven-wrapper.properties](<../banking-backend/auth-service/.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.
- [banking-backend/auth-service/mvnw](<../banking-backend/auth-service/mvnw>) Starts the project-selected Maven version on Unix.
- [banking-backend/auth-service/mvnw.cmd](<../banking-backend/auth-service/mvnw.cmd>) Starts the project-selected Maven version on Windows.
- [banking-backend/auth-service/pom.xml](<../banking-backend/auth-service/pom.xml>) Declares the Java module, dependencies and Maven build plugins.
- [banking-backend/auth-service/README.md](<../banking-backend/auth-service/README.md>) Documents README for auth-service.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/BankingAppApplication.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/BankingAppApplication.java>) Starts the Spring Boot module for Banking App Application. Entry points include `main`.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/config/SecurityConfig.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/config/SecurityConfig.java>) Configures JWT verification and the admin role requirement for management APIs.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/controller/LoginController.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/controller/LoginController.java>) Handles HTTP requests for Login Controller. Entry points include `signup`, `login`, `forgotPassword`, `resetPassword`.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/ForgotPasswordRequest.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/ForgotPasswordRequest.java>) Defines Forgot Password Request.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/LoginRequest.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/LoginRequest.java>) Defines Login Request.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/RegisterRequest.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/RegisterRequest.java>) Defines Register Request.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/ResetPasswordRequest.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/ResetPasswordRequest.java>) Defines Reset Password Request.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/UpdateProfileRequest.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/UpdateProfileRequest.java>) Defines Update Profile Request.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/UserResponse.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/dto/UserResponse.java>) Defines User Response.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/entity/UserDetails.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/entity/UserDetails.java>) Defines User Details.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/repository/LocalRepository.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/repository/LocalRepository.java>) Provides database access for Local Repository.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/security/JwtAuthenticationFilter.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/security/JwtAuthenticationFilter.java>) Defines Jwt Authentication Filter.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/security/JwtUtil.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/security/JwtUtil.java>) Defines Jwt Util. Entry points include `generateToken`, `extractEmail`.
- [banking-backend/auth-service/src/main/java/net/javaguides/banking_app/service/LoginService.java](<../banking-backend/auth-service/src/main/java/net/javaguides/banking_app/service/LoginService.java>) Implements application logic for Login Service. Entry points include `getsignup`, `verify_login`, `getCurrentUser`, `refreshToken`.
- [banking-backend/auth-service/src/main/resources/application.properties](<../banking-backend/auth-service/src/main/resources/application.properties>) Configures Spring properties for this module or test environment.
- [banking-backend/auth-service/src/test/java/net/javaguides/banking_app/BankingAppApplicationTests.java](<../banking-backend/auth-service/src/test/java/net/javaguides/banking_app/BankingAppApplicationTests.java>) Exercises Banking App Application. Cases include context Loads.
- [banking-backend/transaction-service/.gitattributes](<../banking-backend/transaction-service/.gitattributes>) Configures how Git handles project files.
- [banking-backend/transaction-service/.gitignore](<../banking-backend/transaction-service/.gitignore>) Lists local and generated paths Git should ignore.
- [banking-backend/transaction-service/.mvn/wrapper/maven-wrapper.properties](<../banking-backend/transaction-service/.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.
- [banking-backend/transaction-service/mvnw](<../banking-backend/transaction-service/mvnw>) Starts the project-selected Maven version on Unix.
- [banking-backend/transaction-service/mvnw.cmd](<../banking-backend/transaction-service/mvnw.cmd>) Starts the project-selected Maven version on Windows.
- [banking-backend/transaction-service/pom.xml](<../banking-backend/transaction-service/pom.xml>) Declares the Java module, dependencies and Maven build plugins.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/controllers/TranscationController.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/controllers/TranscationController.java>) Handles HTTP requests for Transcation Controller. Entry points include `deposit`, `withdraw`, `transfer`, `getAccountTranscations`.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/dto/DepositRequest.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/dto/DepositRequest.java>) Defines Deposit Request.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/dto/TransferRequest.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/dto/TransferRequest.java>) Defines Transfer Request.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/dto/WithdrawRequest.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/dto/WithdrawRequest.java>) Defines Withdraw Request.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/entity/Transcation.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/entity/Transcation.java>) Defines Transcation.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/repository/TranscationRepository.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/repository/TranscationRepository.java>) Provides database access for Transcation Repository.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/services/TranscationService.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/services/TranscationService.java>) Implements application logic for Transcation Service. Entry points include `deposit`, `withdraw`, `transfer`, `getAccountTranscations`.
- [banking-backend/transaction-service/src/main/java/com/example/transcation_service/TranscationServiceApplication.java](<../banking-backend/transaction-service/src/main/java/com/example/transcation_service/TranscationServiceApplication.java>) Implements application logic for Transcation Service Application. Entry points include `main`, `restClientBuilder`.
- [banking-backend/transaction-service/src/main/resources/application.properties](<../banking-backend/transaction-service/src/main/resources/application.properties>) Configures Spring properties for this module or test environment.

### Root

- [docker-compose.yml](<../docker-compose.yml>) Defines the pgvector database, RAG container, network settings and persistent database volume.

### docs

- [docs/rag-evaluation.md](<../docs/rag-evaluation.md>) Documents rag evaluation for docs.
- [docs/superpowers/plans/2026-12-23-rag.md](<../docs/superpowers/plans/2026-12-23-rag.md>) Documents 2026 12 23 rag for plans.

### frontend

- [frontend/.env.example](<../frontend/.env.example>) Lists configuration variables to supply locally.
- [frontend/Dockerfile](<../frontend/Dockerfile>) Specifies how to build and run the service container.
- [frontend/index.html](<../frontend/index.html>) Supplies the root DOM element where React mounts.
- [frontend/nginx.conf](<../frontend/nginx.conf>) Project nginx file used by frontend.
- [frontend/package-lock.json](<../frontend/package-lock.json>) Pins the npm dependency tree for repeatable installs.
- [frontend/package.json](<../frontend/package.json>) Defines frontend scripts, runtime dependencies and development tools.
- [frontend/postcss.config.js](<../frontend/postcss.config.js>) Defines postcss.config for the frontend area.
- [frontend/README.md](<../frontend/README.md>) Documents README for frontend.
- [frontend/src/api/accountService.ts](<../frontend/src/api/accountService.ts>) Defines account Service for the api area.
- [frontend/src/api/agentService.ts](<../frontend/src/api/agentService.ts>) Defines agent Service for the api area.
- [frontend/src/api/authService.ts](<../frontend/src/api/authService.ts>) Defines auth Service for the api area.
- [frontend/src/api/client.ts](<../frontend/src/api/client.ts>) Defines client for the api area.
- [frontend/src/api/transactionService.ts](<../frontend/src/api/transactionService.ts>) Defines transaction Service for the api area.
- [frontend/src/App.tsx](<../frontend/src/App.tsx>) Connects browser paths to React pages and route guards.
- [frontend/src/components/banking/AccountCard.tsx](<../frontend/src/components/banking/AccountCard.tsx>) Renders the Account Card React component in the banking layer.
- [frontend/src/components/banking/TransactionTable.tsx](<../frontend/src/components/banking/TransactionTable.tsx>) Renders the Transaction Table React component in the banking layer.
- [frontend/src/components/ErrorBoundary.tsx](<../frontend/src/components/ErrorBoundary.tsx>) Renders the Error Boundary React component in the components layer.
- [frontend/src/components/ProtectedRoute.tsx](<../frontend/src/components/ProtectedRoute.tsx>) Checks login and required role before rendering a protected browser route. The backend independently enforces access.
- [frontend/src/components/ToastContainer.tsx](<../frontend/src/components/ToastContainer.tsx>) Renders the Toast Container React component in the components layer.
- [frontend/src/components/ui/Badge.tsx](<../frontend/src/components/ui/Badge.tsx>) Renders the Badge React component in the ui layer.
- [frontend/src/components/ui/Button.tsx](<../frontend/src/components/ui/Button.tsx>) Renders the Button React component in the ui layer.
- [frontend/src/components/ui/Card.tsx](<../frontend/src/components/ui/Card.tsx>) Renders the Card React component in the ui layer.
- [frontend/src/components/ui/Input.tsx](<../frontend/src/components/ui/Input.tsx>) Renders the Input React component in the ui layer.
- [frontend/src/components/ui/Modal.tsx](<../frontend/src/components/ui/Modal.tsx>) Renders the Modal React component in the ui layer.
- [frontend/src/components/ui/Skeleton.tsx](<../frontend/src/components/ui/Skeleton.tsx>) Renders the Skeleton React component in the ui layer.
- [frontend/src/hooks/useBankingData.ts](<../frontend/src/hooks/useBankingData.ts>) Defines use Banking Data for the hooks area.
- [frontend/src/index.css](<../frontend/src/index.css>) Defines the frontend styles in index.css.
- [frontend/src/layouts/DashboardLayout.tsx](<../frontend/src/layouts/DashboardLayout.tsx>) Provides shared dashboard navigation and the administrator knowledge-base entry.
- [frontend/src/lib/utils.ts](<../frontend/src/lib/utils.ts>) Defines utils for the lib area.
- [frontend/src/main.tsx](<../frontend/src/main.tsx>) Mounts the React application and its providers.
- [frontend/src/pages/AccountsPage.tsx](<../frontend/src/pages/AccountsPage.tsx>) Renders the Accounts Page React component in the pages layer.
- [frontend/src/pages/AssistantPage.tsx](<../frontend/src/pages/AssistantPage.tsx>) Sends chat requests and renders answers, execution badges and policy citations.
- [frontend/src/pages/auth/ForgotPasswordPage.tsx](<../frontend/src/pages/auth/ForgotPasswordPage.tsx>) Renders the Forgot Password Page React component in the auth layer.
- [frontend/src/pages/auth/LoginPage.tsx](<../frontend/src/pages/auth/LoginPage.tsx>) Renders the Login Page React component in the auth layer.
- [frontend/src/pages/auth/RegisterPage.tsx](<../frontend/src/pages/auth/RegisterPage.tsx>) Renders the Register Page React component in the auth layer.
- [frontend/src/pages/auth/ResetPasswordPage.tsx](<../frontend/src/pages/auth/ResetPasswordPage.tsx>) Renders the Reset Password Page React component in the auth layer.
- [frontend/src/pages/auth/VerifyOtpPage.tsx](<../frontend/src/pages/auth/VerifyOtpPage.tsx>) Renders the Verify Otp Page React component in the auth layer.
- [frontend/src/pages/DashboardPage.tsx](<../frontend/src/pages/DashboardPage.tsx>) Renders the Dashboard Page React component in the pages layer.
- [frontend/src/pages/FraudPage.tsx](<../frontend/src/pages/FraudPage.tsx>) Renders the Fraud Page React component in the pages layer.
- [frontend/src/pages/InsightsPage.tsx](<../frontend/src/pages/InsightsPage.tsx>) Renders the Insights Page React component in the pages layer.
- [frontend/src/pages/KnowledgeBasePage.tsx](<../frontend/src/pages/KnowledgeBasePage.tsx>) Lets administrators upload policy versions, inspect indexing, reindex, delete and try a retrieval query.
- [frontend/src/pages/LandingPage.tsx](<../frontend/src/pages/LandingPage.tsx>) Renders the Landing Page React component in the pages layer.
- [frontend/src/pages/SettingsPage.tsx](<../frontend/src/pages/SettingsPage.tsx>) Renders the Settings Page React component in the pages layer.
- [frontend/src/pages/TransactionsPage.tsx](<../frontend/src/pages/TransactionsPage.tsx>) Renders the Transactions Page React component in the pages layer.
- [frontend/src/pages/TransferPage.tsx](<../frontend/src/pages/TransferPage.tsx>) Renders the Transfer Page React component in the pages layer.
- [frontend/src/schemas/bankingSchemas.ts](<../frontend/src/schemas/bankingSchemas.ts>) Defines banking Schemas for the schemas area.
- [frontend/src/store/authStore.ts](<../frontend/src/store/authStore.ts>) Defines auth Store for the store area.
- [frontend/src/store/uiStore.ts](<../frontend/src/store/uiStore.ts>) Defines ui Store for the store area.
- [frontend/src/tests/aiAndApi.test.tsx](<../frontend/src/tests/aiAndApi.test.tsx>) Checks ai And Api behavior in the frontend test suite.
- [frontend/src/tests/auth.test.tsx](<../frontend/src/tests/auth.test.tsx>) Checks auth behavior in the frontend test suite.
- [frontend/src/tests/banking.test.tsx](<../frontend/src/tests/banking.test.tsx>) Checks banking behavior in the frontend test suite.
- [frontend/src/tests/setup.ts](<../frontend/src/tests/setup.ts>) Defines setup for the tests area.
- [frontend/src/types/banking.ts](<../frontend/src/types/banking.ts>) Defines TypeScript shapes for the banking API and chat response.
- [frontend/src/vite-env.d.ts](<../frontend/src/vite-env.d.ts>) Defines vite env.d for the src area.
- [frontend/tailwind.config.js](<../frontend/tailwind.config.js>) Defines tailwind.config for the frontend area.
- [frontend/tsconfig.app.json](<../frontend/tsconfig.app.json>) Sets TypeScript compilation rules for tsconfig.app.
- [frontend/tsconfig.json](<../frontend/tsconfig.json>) Sets TypeScript compilation rules for tsconfig.
- [frontend/tsconfig.node.json](<../frontend/tsconfig.node.json>) Sets TypeScript compilation rules for tsconfig.node.
- [frontend/vite.config.ts](<../frontend/vite.config.ts>) Configures the Vite development server, React plugin and import aliases.
- [frontend/vitest.config.ts](<../frontend/vitest.config.ts>) Configures the frontend test runner, browser simulation and setup file.

### Root

- [HELP.md](<../HELP.md>) Documents HELP for .

### infrastructure

- [infrastructure/api-gateway/.mvn/wrapper/maven-wrapper.properties](<../infrastructure/api-gateway/.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.
- [infrastructure/api-gateway/mvnw](<../infrastructure/api-gateway/mvnw>) Starts the project-selected Maven version on Unix.
- [infrastructure/api-gateway/mvnw.cmd](<../infrastructure/api-gateway/mvnw.cmd>) Starts the project-selected Maven version on Windows.
- [infrastructure/api-gateway/pom.xml](<../infrastructure/api-gateway/pom.xml>) Declares the Java module, dependencies and Maven build plugins.
- [infrastructure/api-gateway/src/main/java/com/bankmind/gateway/ApiGatewayApplication.java](<../infrastructure/api-gateway/src/main/java/com/bankmind/gateway/ApiGatewayApplication.java>) Starts the Spring Boot module for Api Gateway Application. Entry points include `main`.
- [infrastructure/api-gateway/src/main/resources/application.yml](<../infrastructure/api-gateway/src/main/resources/application.yml>) Configures this service or its test environment.

- [infrastructure/api-gateway/src/test/java/com/bankmind/gateway/ApiGatewayApplicationTests.java](<../infrastructure/api-gateway/src/test/java/com/bankmind/gateway/ApiGatewayApplicationTests.java>) Exercises Api Gateway Application. Cases include context Loads.
- [infrastructure/discovery-server/.mvn/wrapper/maven-wrapper.properties](<../infrastructure/discovery-server/.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.
- [infrastructure/discovery-server/mvnw](<../infrastructure/discovery-server/mvnw>) Starts the project-selected Maven version on Unix.
- [infrastructure/discovery-server/mvnw.cmd](<../infrastructure/discovery-server/mvnw.cmd>) Starts the project-selected Maven version on Windows.
- [infrastructure/discovery-server/pom.xml](<../infrastructure/discovery-server/pom.xml>) Declares the Java module, dependencies and Maven build plugins.
- [infrastructure/discovery-server/src/main/java/com/bankmind/discovery/DiscoveryServerApplication.java](<../infrastructure/discovery-server/src/main/java/com/bankmind/discovery/DiscoveryServerApplication.java>) Starts the Spring Boot module for Discovery Server Application. Entry points include `main`.
- [infrastructure/discovery-server/src/main/resources/application.yml](<../infrastructure/discovery-server/src/main/resources/application.yml>) Configures this service or its test environment.
- [infrastructure/discovery-server/src/test/java/com/bankmind/discovery/DiscoveryServerApplicationTests.java](<../infrastructure/discovery-server/src/test/java/com/bankmind/discovery/DiscoveryServerApplicationTests.java>) Exercises Discovery Server Application. Cases include context Loads.

### knowledge-base

- [knowledge-base/account/account-opening-policy.md](<../knowledge-base/account/account-opening-policy.md>) Fictional account guidance on account opening policy. Used as source evidence during retrieval.
- [knowledge-base/account/account-types.md](<../knowledge-base/account/account-types.md>) Fictional account guidance on account types. Used as source evidence during retrieval.
- [knowledge-base/account/minimum-balance-policy.md](<../knowledge-base/account/minimum-balance-policy.md>) Fictional account guidance on minimum balance policy. Used as source evidence during retrieval.
- [knowledge-base/evaluation/questions.jsonl](<../knowledge-base/evaluation/questions.jsonl>) Contains evaluation questions and expected evidence in one JSON record per line.
- [knowledge-base/financial/budgeting-guide.md](<../knowledge-base/financial/budgeting-guide.md>) Fictional financial guidance on budgeting guide. Used as source evidence during retrieval.
- [knowledge-base/financial/savings-guide.md](<../knowledge-base/financial/savings-guide.md>) Fictional financial guidance on savings guide. Used as source evidence during retrieval.
- [knowledge-base/fraud/fraud-prevention.md](<../knowledge-base/fraud/fraud-prevention.md>) Fictional fraud guidance on fraud prevention. Used as source evidence during retrieval.
- [knowledge-base/fraud/suspicious-transaction-guidelines.md](<../knowledge-base/fraud/suspicious-transaction-guidelines.md>) Fictional fraud guidance on suspicious transaction guidelines. Used as source evidence during retrieval.
- [knowledge-base/security/banking-security.md](<../knowledge-base/security/banking-security.md>) Fictional security guidance on banking security. Used as source evidence during retrieval.
- [knowledge-base/security/kyc-guidelines.md](<../knowledge-base/security/kyc-guidelines.md>) Fictional security guidance on kyc guidelines. Used as source evidence during retrieval.
- [knowledge-base/security/password-policy.md](<../knowledge-base/security/password-policy.md>) Fictional security guidance on password policy. Used as source evidence during retrieval.
- [knowledge-base/support/banking-faq.md](<../knowledge-base/support/banking-faq.md>) Fictional support guidance on banking faq. Used as source evidence during retrieval.
- [knowledge-base/support/customer-support-policy.md](<../knowledge-base/support/customer-support-policy.md>) Fictional support guidance on customer support policy. Used as source evidence during retrieval.
- [knowledge-base/transaction/refund-policy.md](<../knowledge-base/transaction/refund-policy.md>) Fictional transaction guidance on refund policy. Used as source evidence during retrieval.
- [knowledge-base/transaction/transaction-limits.md](<../knowledge-base/transaction/transaction-limits.md>) Fictional transaction guidance on transaction limits. Used as source evidence during retrieval.
- [knowledge-base/transaction/transfer-policy.md](<../knowledge-base/transaction/transfer-policy.md>) Fictional transaction guidance on transfer policy. Used as source evidence during retrieval.

### Root

- [mvnw](<../mvnw>) Starts the project-selected Maven version on Unix.
- [mvnw.cmd](<../mvnw.cmd>) Starts the project-selected Maven version on Windows.

### rag-service

- [rag-service/.mvn/wrapper/maven-wrapper.properties](<../rag-service/.mvn/wrapper/maven-wrapper.properties>) Selects the Maven distribution used by the wrapper.
- [rag-service/Dockerfile](<../rag-service/Dockerfile>) Specifies how to build and run the service container.
- [rag-service/mvnw](<../rag-service/mvnw>) Starts the project-selected Maven version on Unix.
- [rag-service/mvnw.cmd](<../rag-service/mvnw.cmd>) Starts the project-selected Maven version on Windows.
- [rag-service/pom.xml](<../rag-service/pom.xml>) Declares the Java module, dependencies and Maven build plugins.
- [rag-service/src/main/java/com/bankmind/rag/config/EmbeddingConfig.java](<../rag-service/src/main/java/com/bankmind/rag/config/EmbeddingConfig.java>) Builds the configured embedding model and the pgvector store. Maps metadata to the JSONB column created by Flyway.
- [rag-service/src/main/java/com/bankmind/rag/config/RagProperties.java](<../rag-service/src/main/java/com/bankmind/rag/config/RagProperties.java>) Binds settings such as chunk size, overlap, service key and embedding dimension. Rejects overlap as large as a chunk.
- [rag-service/src/main/java/com/bankmind/rag/controller/DocumentController.java](<../rag-service/src/main/java/com/bankmind/rag/controller/DocumentController.java>) Accepts admin uploads, version updates, list/status requests, deletion, reindex requests and playground searches.
- [rag-service/src/main/java/com/bankmind/rag/controller/HealthController.java](<../rag-service/src/main/java/com/bankmind/rag/controller/HealthController.java>) Provides an HTTP handler for checking RAG service availability.
- [rag-service/src/main/java/com/bankmind/rag/controller/RetrievalController.java](<../rag-service/src/main/java/com/bankmind/rag/controller/RetrievalController.java>) Validates service credentials and user identity before an internal search.
- [rag-service/src/main/java/com/bankmind/rag/dto/DocumentView.java](<../rag-service/src/main/java/com/bankmind/rag/dto/DocumentView.java>) Shapes the document and version data returned to the management UI.
- [rag-service/src/main/java/com/bankmind/rag/dto/RetrievalRequest.java](<../rag-service/src/main/java/com/bankmind/rag/dto/RetrievalRequest.java>) Describes the question, categories, result limit, score cutoff and optional version/document filters.
- [rag-service/src/main/java/com/bankmind/rag/dto/RetrievalResponse.java](<../rag-service/src/main/java/com/bankmind/rag/dto/RetrievalResponse.java>) Returns evidence passages with their references and retrieval timing.
- [rag-service/src/main/java/com/bankmind/rag/entity/DocumentVersion.java](<../rag-service/src/main/java/com/bankmind/rag/entity/DocumentVersion.java>) Database entity for an uploaded revision, including content, checksum, status, effective date and generation identifier.
- [rag-service/src/main/java/com/bankmind/rag/entity/KnowledgeDocument.java](<../rag-service/src/main/java/com/bankmind/rag/entity/KnowledgeDocument.java>) Database entity for a logical document, including name, category and classification.
- [rag-service/src/main/java/com/bankmind/rag/exception/ApiExceptionHandler.java](<../rag-service/src/main/java/com/bankmind/rag/exception/ApiExceptionHandler.java>) Converts handled failures into HTTP responses.
- [rag-service/src/main/java/com/bankmind/rag/RagServiceApplication.java](<../rag-service/src/main/java/com/bankmind/rag/RagServiceApplication.java>) Starts Spring Boot, discovers configuration properties and enables the scheduled ingestion worker.
- [rag-service/src/main/java/com/bankmind/rag/repository/DocumentRepository.java](<../rag-service/src/main/java/com/bankmind/rag/repository/DocumentRepository.java>) Searches logical documents and locks a document during conflicting changes.
- [rag-service/src/main/java/com/bankmind/rag/repository/VersionRepository.java](<../rag-service/src/main/java/com/bankmind/rag/repository/VersionRepository.java>) Finds revisions, detects duplicates and selects queued work.
- [rag-service/src/main/java/com/bankmind/rag/security/SecurityConfig.java](<../rag-service/src/main/java/com/bankmind/rag/security/SecurityConfig.java>) Configures JWT verification and the admin role requirement for management APIs.
- [rag-service/src/main/java/com/bankmind/rag/service/DemoSeeder.java](<../rag-service/src/main/java/com/bankmind/rag/service/DemoSeeder.java>) Optionally submits the fictional development corpus through the upload service.
- [rag-service/src/main/java/com/bankmind/rag/service/DocumentIngestionService.java](<../rag-service/src/main/java/com/bankmind/rag/service/DocumentIngestionService.java>) Claims a pending version, parses it, embeds batches and publishes its indexed state. Records failures.
- [rag-service/src/main/java/com/bankmind/rag/service/DocumentParsingService.java](<../rag-service/src/main/java/com/bankmind/rag/service/DocumentParsingService.java>) Uses Tika for PDF/DOCX, decodes plain text, splits sections and makes overlapping token chunks.
- [rag-service/src/main/java/com/bankmind/rag/service/DocumentService.java](<../rag-service/src/main/java/com/bankmind/rag/service/DocumentService.java>) Computes a checksum, detects duplicates and queues a version. Also implements listing, deletion and reindexing.
- [rag-service/src/main/java/com/bankmind/rag/service/DocumentValidationService.java](<../rag-service/src/main/java/com/bankmind/rag/service/DocumentValidationService.java>) Checks size, extension and basic file structure. Bounds expansion of uploaded DOCX archives.
- [rag-service/src/main/java/com/bankmind/rag/service/KnowledgeSafety.java](<../rag-service/src/main/java/com/bankmind/rag/service/KnowledgeSafety.java>) Screens text for common secrets and instruction-like content and masks patterns in retrieval queries. Pattern checks cannot identify all sensitive data.
- [rag-service/src/main/java/com/bankmind/rag/service/RetrievalService.java](<../rag-service/src/main/java/com/bankmind/rag/service/RetrievalService.java>) Selects eligible public, active, indexed and effective versions, asks pgvector for matches and records search counts and elapsed time.
- [rag-service/src/main/resources/application.yml](<../rag-service/src/main/resources/application.yml>) Configures this service or its test environment.
- [rag-service/src/main/resources/db/migration/V1__knowledge.sql](<../rag-service/src/main/resources/db/migration/V1__knowledge.sql>) Creates the database structures for the V1  knowledge migration.
- [rag-service/src/test/java/com/bankmind/rag/config/EmbeddingDimensionsTest.java](<../rag-service/src/test/java/com/bankmind/rag/config/EmbeddingDimensionsTest.java>) Exercises Embedding Dimensions. Cases include rejects Invalid Dimensions, rejects Overlap Equal To Chunk.
- [rag-service/src/test/java/com/bankmind/rag/controller/DocumentControllerTest.java](<../rag-service/src/test/java/com/bankmind/rag/controller/DocumentControllerTest.java>) Exercises Document Controller. Cases include denies Anonymous Management, denies Client Management.
- [rag-service/src/test/java/com/bankmind/rag/service/DocumentValidationServiceTest.java](<../rag-service/src/test/java/com/bankmind/rag/service/DocumentValidationServiceTest.java>) Exercises Document Validation Service. Cases include accepts Markdown, rejects Empty, rejects Executable.
- [rag-service/src/test/java/com/bankmind/rag/service/KnowledgeSafetyTest.java](<../rag-service/src/test/java/com/bankmind/rag/service/KnowledgeSafetyTest.java>) Exercises Knowledge Safety. Cases include rejects Credentials, rejects Customer Balance, accepts Guidance.
- [rag-service/src/test/java/com/bankmind/rag/service/RetrievalPolicyTest.java](<../rag-service/src/test/java/com/bankmind/rag/service/RetrievalPolicyTest.java>) Exercises Retrieval Policy. Cases include removes Email From Embedding Query, masks Amounts, rejects Jwt.
- [rag-service/src/test/resources/application.yml](<../rag-service/src/test/resources/application.yml>) Configures this service or its test environment.

