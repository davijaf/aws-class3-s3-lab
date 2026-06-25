# aws-class3-s3-lab

API REST mínima em **Java 21 + Spring Boot 3 + AWS SDK for Java v2** para o lab de **Amazon S3** do treinamento AWS (trilha Java → AWS, SAA-C03 / DVA-C02).

Foco exclusivo em **S3 + health check**: upload, listagem (com "pastas"), leitura e metadados de objetos em um bucket **privado** — sem RDS/JPA, SNS, SQS ou DynamoDB.

## Stack

- Java 21
- Spring Boot 3.5 (`web` + `actuator`)
- AWS SDK for Java v2 (`software.amazon.awssdk:s3`)
- Maven

## Autenticação — sem access key no código

O `S3Client` usa **`DefaultCredentialsProvider`**, que resolve credenciais pela cadeia padrão da AWS:

- **Local:** variáveis de ambiente ou `~/.aws/credentials`
- **Na EC2:** a **IAM Role da instância** (instance profile) via IMDS

Nenhuma access key fica no código ou no repositório. A região está fixada em `us-east-2` (`S3Config`).

## Configuração — variáveis sensíveis no `.env`

O nome do bucket (que embute o account ID) **não** é versionado. Ele é lido de um `.env` local via `spring.config.import`:

```bash
cp .env.example .env
# edite .env e defina o seu bucket:
# AWS_S3_BUCKET=meu-bucket-s3
```

`application.yml` injeta o valor com `${AWS_S3_BUCKET}`; o `.env` está no `.gitignore`. Em produção (EC2) a mesma variável pode vir do ambiente do processo, sem `.env`.

## Como rodar

```bash
mvn clean package -DskipTests
mvn spring-boot:run
# ou: java -jar target/class3-0.0.1-SNAPSHOT.jar
```

A aplicação sobe em `http://localhost:8080` (sem depender de banco).

## Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| `GET`  | `/health` | Health check (`{"status":"UP"}`) |
| `POST` | `/s3/upload` | Upload (multipart `file`), `prefix` opcional |
| `GET`  | `/s3/objects` | Lista objetos e "pastas" da raiz (ou `?prefix=`) |
| `GET`  | `/s3/file?key=` | Serve o conteúdo do objeto **inline** |
| `GET`  | `/s3/metadata?key=` | Metadados (tamanho, content-type, eTag) |

### Exemplos (`curl`)

```bash
curl http://localhost:8080/health

# upload (raiz e com prefixo)
curl -F "file=@arquivo.pdf" http://localhost:8080/s3/upload
curl -F "file=@arquivo.pdf" "http://localhost:8080/s3/upload?prefix=aula-java/"

# listar
curl http://localhost:8080/s3/objects
curl "http://localhost:8080/s3/objects?prefix=aula-java/"

# abrir o conteúdo / metadados (key = caminho completo, com prefixo)
curl "http://localhost:8080/s3/file?key=aula-java/arquivo.pdf"
curl "http://localhost:8080/s3/metadata?key=aula-java/arquivo.pdf"
```

## Estrutura

```
com.aws.class3
├── Class3Application
├── health/controller/HealthController     # GET /health
└── s3
    ├── config/S3Config                     # S3Client: us-east-2 + DefaultCredentialsProvider
    ├── controller/S3Controller             # endpoints /s3/*
    ├── service/S3Service                    # operações S3 (bucket via ${AWS_S3_BUCKET})
    └── exception/S3ExceptionHandler         # 404 / 403 / erros do S3
```

## Tratamento de erros

`@RestControllerAdvice` mapeia:

- `NoSuchKeyException` → **404** (objeto inexistente)
- `S3Exception` → repassa o status real da AWS (ex.: **403** AccessDenied)
- `IOException` → **400** (falha ao ler o upload)

Respostas de erro não vazam stack trace (`server.error.include-stacktrace=never`).

## Notas de segurança

- O bucket permanece **privado**: o conteúdo é servido pelo app (proxy em `/s3/file`), nunca por URL pública do S3.
- Variáveis sensíveis ficam no `.env` (fora do versionamento).
- Actuator expõe **apenas** `/health` (`management.endpoints.web.exposure.include=health`).
- "Pastas" no S3 são apenas prefixos de key; o `delimiter("/")` as agrupa em `folders`.

---

Lab de estudo — pós-graduação Java Elite + treinamento AWS.
