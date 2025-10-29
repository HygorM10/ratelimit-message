# 🚦 Rate Limit Message API

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.25-purple.svg)](https://kotlinlang.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.7-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

> Uma API reativa construída com Spring WebFlux e Kotlin que demonstra implementação de **rate limiting** distribuído usando Bucket4j e Redis.

## 📋 Índice

- [Sobre o Projeto](#-sobre-o-projeto)
- [Tecnologias](#-tecnologias)
- [Pré-requisitos](#-pré-requisitos)
- [Instalação](#-instalação)
- [Configuração](#️-configuração)
- [Como Usar](#-como-usar)
- [Testando o Rate Limit](#-testando-o-rate-limit)
- [Testes de Carga com K6](#-testes-de-carga-com-k6)
- [Estrutura do Projeto](#-estrutura-do-projeto)
- [Configuração do Rate Limit](#-configuração-do-rate-limit)
- [API Endpoints](#-api-endpoints)
- [Docker](#-docker)
- [Troubleshooting](#-troubleshooting)
- [Contribuindo](#-contribuindo)

## 🎯 Sobre o Projeto

Este projeto demonstra a implementação de **rate limiting** em uma API reativa, utilizando:

- **Bucket4j**: Biblioteca Java para implementação do algoritmo Token Bucket
- **Redis**: Cache distribuído para armazenar os buckets de rate limit
- **Spring WebFlux**: Framework reativo para construir aplicações não-bloqueantes
- **Lettuce**: Cliente Redis reativo

O rate limiting é aplicado por `X-Request-ID`, permitindo que cada cliente tenha seu próprio limite de requisições independente.

### ✨ Características

- 🔄 **API Reativa**: Construída com Spring WebFlux para alta performance
- 🎯 **Rate Limiting Distribuído**: Usando Redis para compartilhar estado entre instâncias
- 🔑 **Controle por Request ID**: Cada cliente identificado por `X-Request-ID` tem seu próprio limite
- ⚡ **Alta Performance**: Lettuce client reativo para comunicação com Redis
- 🐳 **Docker Ready**: Docker Compose para ambiente de desenvolvimento
- 📊 **Monitoramento**: Spring Actuator para métricas e health checks

## 🛠 Tecnologias

Este projeto foi desenvolvido com as seguintes tecnologias:

| Tecnologia | Versão | Descrição |
|------------|--------|-----------|
| **Kotlin** | 1.9.25 | Linguagem de programação principal |
| **Java** | 21 | Runtime JVM |
| **Spring Boot** | 3.5.7 | Framework de aplicação |
| **Spring WebFlux** | - | Framework reativo |
| **Bucket4j** | 8.15.0 | Implementação de rate limiting |
| **Redis** | latest | Cache distribuído |
| **Lettuce** | 7.0.0 | Cliente Redis reativo |
| **Maven** | - | Gerenciador de dependências |
| **Docker** | - | Containerização |

## 📦 Pré-requisitos

Antes de começar, você precisará ter instalado:

- [Java 21](https://adoptium.net/) ou superior
- [Maven](https://maven.apache.org/) (ou use o wrapper `./mvnw` incluído)
- [Docker](https://www.docker.com/) e [Docker Compose](https://docs.docker.com/compose/)
- [Git](https://git-scm.com/)

## 🚀 Instalação

### 1. Clone o repositório

```bash
git clone https://github.com/hygorm10/ratelimit-message.git
cd ratelimit-message
```

### 2. Inicie o Redis com Docker Compose

```bash
docker-compose up -d
```

Isso iniciará um container Redis na porta `6379` com as seguintes configurações:
- Salvamento automático a cada 60 segundos se houver pelo menos 1 alteração
- Log level: warning

### 3. Compile o projeto

```bash
./mvnw clean install
```

### 4. Execute a aplicação

```bash
./mvnw spring-boot:run
```

A aplicação estará disponível em `http://localhost:8080`

## ⚙️ Configuração

### application.yml

A configuração principal está em `src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: ratelimit-message
  data:
    redis:
      port: 6379

bucket4j:
  enabled: true
  cache-to-use: redis-lettuce
  filter-config-caching-enabled: true
  filter-config-cache-name: filterConfigCache
  filters:
    - cache-name: rate-limit-buckets
      id: rate-limit-messages
      filter-method: webflux
      rate-limits:
        - cache-key: getHeaders().getFirst('X-Request-ID')
          execute-predicates:
            - name: PATH=/messages**
            - name: METHOD=GET
          bandwidths:
            - capacity: 5
              time: 10
              unit: minutes
              refill-speed: greedy
```

### Variáveis de Ambiente

Você pode sobrescrever as configurações usando variáveis de ambiente:

```bash
export SPRING_DATA_REDIS_PORT=6379
```

## 📖 Como Usar

### Fazendo uma requisição simples

```bash
curl -X GET http://localhost:8080/messages \
  -H "X-Request-ID: user123"
```

**Resposta:**
```
Hello World! Id: user123
```

### Verificar headers de rate limit

```bash
curl -i -X GET http://localhost:8080/messages \
  -H "X-Request-ID: user123"
```

**Resposta com headers:**
```
HTTP/1.1 200 OK
X-Rate-Limit-Remaining: 4
Content-Type: text/plain;charset=UTF-8
Content-Length: 26

Hello World! Id: user123
```

## 🧪 Testando o Rate Limit

### Teste 1: Verificar limite de requisições

Execute este script para fazer 7 requisições (limite é 5):

```bash
for i in {1..7}; do
  echo "Requisição $i:"
  curl -i -X GET http://localhost:8080/messages \
    -H "X-Request-ID: test-user" 2>/dev/null | head -n 1
  sleep 1
done
```

**Resultado esperado:**
- Requisições 1-5: `HTTP/1.1 200 OK`
- Requisições 6-7: `HTTP/1.1 429 Too Many Requests`

### Teste 2: Diferentes usuários têm limites independentes

```bash
# Usuário 1 - 5 requisições
for i in {1..5}; do
  curl -X GET http://localhost:8080/messages -H "X-Request-ID: user1"
done

# Usuário 2 - Ainda pode fazer requisições
curl -X GET http://localhost:8080/messages -H "X-Request-ID: user2"
```

### Teste 3: Verificar resposta de erro 429

```bash
# Esgote o limite
for i in {1..6}; do
  curl -X GET http://localhost:8080/messages -H "X-Request-ID: rate-limit-test"
done
```

**Resposta 429:**
```json
{
  "status": 429,
  "error": "Too Many Requests",
  "message": "You have exhausted your API Request Quota"
}
```

### Teste 4: Usar ferramentas de carga

#### Com Apache Bench:
```bash
ab -n 100 -c 10 -H "X-Request-ID: load-test" http://localhost:8080/messages
```

#### Com curl e parallel:
```bash
seq 1 20 | parallel -j 5 'curl -X GET http://localhost:8080/messages -H "X-Request-ID: parallel-test"'
```

## 🚀 Testes de Carga com K6

Este projeto inclui testes de performance usando [K6](https://k6.io/), uma ferramenta moderna de teste de carga open-source.

### 📥 Instalando o K6

#### macOS (usando Homebrew):
```bash
brew install k6
```

#### Linux (Debian/Ubuntu):
```bash
sudo gpg -k
sudo gpg --no-default-keyring --keyring /usr/share/keyrings/k6-archive-keyring.gpg --keyserver hkp://keyserver.ubuntu.com:80 --recv-keys C5AD17C747E3415A3642D57D77C6C491D6AC1D69
echo "deb [signed-by=/usr/share/keyrings/k6-archive-keyring.gpg] https://dl.k6.io/deb stable main" | sudo tee /etc/apt/sources.list.d/k6.list
sudo apt-get update
sudo apt-get install k6
```

#### Windows (usando Chocolatey):
```powershell
choco install k6
```

#### Outras opções:
```bash
# Usando Docker
docker pull grafana/k6:latest

# Usando npm/yarn (não recomendado para produção)
npm install -g k6
```

Para mais opções de instalação, visite: https://k6.io/docs/get-started/installation/

### 📝 Script de Teste

O projeto inclui um script de teste em `k6/test-messages.js`:

```javascript
import { check, sleep } from 'k6';
import http from 'k6/http';

export let options = {
  vus: 1,        // Virtual Users (usuários simultâneos)
  iterations: 100 // Total de iterações
};

const BASE_URL = 'http://localhost:8080';

export default function () {
  const now = new Date().toISOString();
  
  // Simula 2 usuários diferentes
  const ids = ['123', '321'];
  const randomId = ids[Math.floor(Math.random() * ids.length)];

  const res = http.get(`${BASE_URL}/messages`, {
    headers: {
      'X-Request-ID': randomId
    }
  });

  console.log(`[${now}] Response status: ${res.status} | Body: ${res.body}`);

  check(res, {
    'status is 200': (r) => r.status >= 200 && r.status < 300,
  });
}
```

### 🏃 Executando os Testes

#### Teste básico (100 requisições com 1 usuário virtual):
```bash
k6 run k6/test-messages.js
```

#### Teste com múltiplos usuários virtuais:
```bash
k6 run --vus 5 --iterations 50 k6/test-messages.js
```

#### Teste baseado em duração:
```bash
k6 run --vus 10 --duration 30s k6/test-messages.js
```

#### Teste com rampa de usuários (stages):
```bash
k6 run --stage 10s:5,30s:10,10s:0 k6/test-messages.js
```

#### Executar com Docker:
```bash
docker run --rm -i --network="host" grafana/k6:latest run - < k6/test-messages.js
```

### 📊 Interpretando os Resultados

Após executar o teste, você verá uma saída similar a:

```
     ✓ status is 200

     checks.........................: 45.00% ✓ 45      ✗ 55   
     data_received..................: 5.2 kB 260 B/s
     data_sent......................: 8.4 kB 420 B/s
     http_req_blocked...............: avg=12.45µs min=1µs   med=3µs   max=1.2ms  p(90)=5µs   p(95)=8µs  
     http_req_connecting............: avg=7.8µs   min=0s    med=0s    max=890µs  p(90)=0s    p(95)=0s   
     http_req_duration..............: avg=45.67ms min=5.2ms med=42ms  max=125ms  p(90)=78ms  p(95)=95ms 
     http_req_failed................: 55.00% ✓ 55      ✗ 45   
     http_req_receiving.............: avg=89.7µs  min=15µs  med=78µs  max=456µs  p(90)=145µs p(95)=198µs
     http_req_sending...............: avg=34.2µs  min=7µs   med=28µs  max=123µs  p(90)=56µs  p(95)=78µs 
     http_req_tls_handshaking.......: avg=0s      min=0s    med=0s    max=0s     p(90)=0s    p(95)=0s   
     http_req_waiting...............: avg=45.54ms min=5.1ms med=41.9ms max=124ms p(90)=77.8ms p(95)=94.7ms
     http_reqs......................: 100    5/s
     iteration_duration.............: avg=46.2ms  min=5.5ms med=42.5ms max=126ms p(90)=78.9ms p(95)=95.8ms
     iterations.....................: 100    5/s
     vus............................: 1      min=1     max=1  
     vus_max........................: 1      min=1     max=1  
```

**Métricas importantes:**

- **checks**: Porcentagem de requisições que passaram nos checks (✓ sucesso, ✗ falha por rate limit)
- **http_req_duration**: Tempo de resposta das requisições
- **http_req_failed**: Taxa de falhas (429 por rate limit)
- **http_reqs**: Total de requisições e taxa por segundo

### 🎯 Cenários de Teste Comuns

#### 1. Testar o Rate Limit com um único usuário:
```bash
# Deve ver aproximadamente 5 sucessos e o resto 429
k6 run --vus 1 --iterations 10 k6/test-messages.js
```

#### 2. Testar múltiplos usuários independentes:
Edite `k6/test-messages.js` e adicione mais IDs no array:
```javascript
const ids = ['user1', 'user2', 'user3', 'user4', 'user5'];
```

#### 3. Teste de stress (aumentar gradualmente):
```bash
k6 run --stage 5s:2,10s:5,10s:10,5s:0 k6/test-messages.js
```

#### 4. Teste de spike (pico repentino):
```bash
k6 run --stage 5s:1,0s:20,5s:1,5s:0 k6/test-messages.js
```

### 📈 Gerando Relatórios

#### Exportar resultados em JSON:
```bash
k6 run --out json=test-results.json k6/test-messages.js
```

#### Enviar métricas para InfluxDB:
```bash
k6 run --out influxdb=http://localhost:8086/k6 k6/test-messages.js
```

#### Usar K6 Cloud (requer conta):
```bash
k6 cloud k6/test-messages.js
```

### 🔍 Debugging

Para ver mais detalhes durante a execução:

```bash
# Mostrar logs HTTP
k6 run --http-debug k6/test-messages.js

# Aumentar verbosidade
k6 run --verbose k6/test-messages.js

# Ver apenas requisições com falha
k6 run --http-debug="full" k6/test-messages.js 2>&1 | grep "429"
```

### 💡 Dicas para Testes de Rate Limit

1. **Limpe o cache do Redis entre testes:**
   ```bash
   docker exec -it some-redis redis-cli FLUSHALL
   ```

2. **Monitore o Redis durante os testes:**
   ```bash
   docker exec -it some-redis redis-cli MONITOR
   ```

3. **Use IDs únicos para isolar testes:**
   ```javascript
   const uniqueId = `test-${Date.now()}-${__VU}-${__ITER}`;
   ```

4. **Adicione delays para testar o refill:**
   ```javascript
   sleep(120); // Aguardar 2 minutos para tokens serem reabastecidos
   ```

## 📁 Estrutura do Projeto

```
ratelimit-message/
├── k6/
│   └── test-messages.js                             # Testes de carga K6
├── src/
│   ├── main/
│   │   ├── kotlin/
│   │   │   └── io/github/hygorm10/ratelimitmessage/
│   │   │       ├── RatelimitMessageApplication.kt  # Classe principal
│   │   │       ├── MessageController.kt            # Controller REST
│   │   │       └── LettuceConfiguration.kt         # Configuração Redis
│   │   └── resources/
│   │       └── application.yml                      # Configurações
│   └── test/
│       └── kotlin/
│           └── io/github/hygorm10/ratelimitmessage/
│               └── RatelimitMessageApplicationTests.kt
├── docker-compose.yml                               # Docker Compose
├── pom.xml                                          # Maven dependencies
├── mvnw                                             # Maven wrapper (Unix)
├── mvnw.cmd                                         # Maven wrapper (Windows)
└── README.md                                        # Este arquivo
```

### Principais Arquivos

#### 🎯 MessageController.kt
```kotlin
@RestController
@RequestMapping("/messages")
class MessageController {
    @GetMapping
    fun getMessage(@RequestHeader("X-Request-ID") requestId: String): Mono<String> {
        return Mono.just("Hello World! Id: $requestId")
    }
}
```

Controller reativo que retorna uma mensagem com o ID da requisição.

#### ⚙️ LettuceConfiguration.kt
```kotlin
@Configuration
class LettuceConfiguration {
    @Bean
    fun redisClient(@Value("\${spring.data.redis.port}") port: String): RedisClient {
        return RedisClient.create("redis://localhost:$port/")
    }
}
```

Configuração do cliente Lettuce para conexão com Redis.

## 🎛 Configuração do Rate Limit

### Parâmetros Configuráveis

| Parâmetro | Valor | Descrição |
|-----------|-------|-----------|
| **capacity** | 5 | Número máximo de tokens (requisições) |
| **time** | 10 | Período de tempo |
| **unit** | minutes | Unidade de tempo (seconds, minutes, hours, days) |
| **refill-speed** | greedy | Estratégia de reabastecimento (greedy ou interval) |

### Personalizar Limites

Para alterar os limites, edite `application.yml`:

```yaml
bandwidths:
  - capacity: 10           # Aumentar para 10 requisições
    time: 1                # Em 1 minuto
    unit: minutes
    refill-speed: greedy
```

### Estratégias de Refill

- **greedy**: Reabastecer tokens assim que possível (padrão)
- **interval**: Reabastecer todos os tokens de uma vez após o período

## 🔌 API Endpoints

### GET /messages

Retorna uma mensagem de saudação.

**Headers obrigatórios:**
- `X-Request-ID`: Identificador único do cliente

**Exemplo de requisição:**
```bash
curl -X GET http://localhost:8080/messages \
  -H "X-Request-ID: my-unique-id"
```

**Respostas:**

| Status | Descrição | Corpo |
|--------|-----------|-------|
| 200 | Sucesso | `Hello World! Id: {requestId}` |
| 429 | Rate limit excedido | Mensagem de erro JSON |
| 400 | Header ausente | Erro de validação |

### Actuator Endpoints

Spring Actuator está habilitado para monitoramento:

- **Health**: `http://localhost:8080/actuator/health`
- **Info**: `http://localhost:8080/actuator/info`
- **Metrics**: `http://localhost:8080/actuator/metrics`

## 🐳 Docker

### Gerenciar Redis

#### Iniciar Redis:
```bash
docker-compose up -d
```

#### Ver logs do Redis:
```bash
docker-compose logs -f redis
```

#### Parar Redis:
```bash
docker-compose down
```

#### Acessar Redis CLI:
```bash
docker exec -it some-redis redis-cli
```

#### Comandos úteis no Redis CLI:
```bash
# Ver todas as chaves
KEYS *

# Ver informações de uma chave
TTL rate-limit-buckets

# Limpar todas as chaves (resetar rate limits)
FLUSHALL

# Sair
exit
```

### Docker Compose Configuração

O `docker-compose.yml` inclui:

```yaml
version: '3.8'

services:
  redis:
    image: redis:latest
    container_name: some-redis
    ports:
      - "6379:6379"
    command: redis-server --save 60 1 --loglevel warning
    restart: unless-stopped
```

## 🔧 Troubleshooting

### Problema: Não consigo conectar ao Redis

**Solução:**
```bash
# Verificar se Redis está rodando
docker ps | grep redis

# Se não estiver, iniciar
docker-compose up -d

# Verificar logs
docker-compose logs redis
```

### Problema: Rate limit não está funcionando

**Solução:**
```bash
# Verificar se você está enviando o header X-Request-ID
curl -v -X GET http://localhost:8080/messages -H "X-Request-ID: test"

# Limpar cache do Redis
docker exec -it some-redis redis-cli FLUSHALL
```

### Problema: Porta 6379 já em uso

**Solução:**
```bash
# Encontrar processo usando a porta
lsof -i :6379

# Matar o processo ou mudar a porta no application.yml
spring:
  data:
    redis:
      port: 6380  # Nova porta
```

### Problema: Erro ao compilar

**Solução:**
```bash
# Limpar e recompilar
./mvnw clean install -U

# Se persistir, remover cache do Maven
rm -rf ~/.m2/repository
./mvnw clean install
```

### Logs de Debug

Para ver logs detalhados do Bucket4j, a configuração já está habilitada:

```yaml
logging:
  level:
    com.giffing.bucket4j: debug
```

## 📊 Monitoramento

### Métricas Disponíveis

Acesse `http://localhost:8080/actuator/metrics` para ver todas as métricas disponíveis.

### Health Check

```bash
curl http://localhost:8080/actuator/health
```

**Resposta:**
```json
{
  "status": "UP"
}
```

## 🤝 Contribuindo

Contribuições são bem-vindas! Para contribuir:

1. Fork o projeto
2. Crie uma branch para sua feature (`git checkout -b feature/AmazingFeature`)
3. Commit suas mudanças (`git commit -m 'Add some AmazingFeature'`)
4. Push para a branch (`git push origin feature/AmazingFeature`)
5. Abra um Pull Request

## 📝 Licença

Este projeto está sob a licença MIT. Veja o arquivo `LICENSE` para mais detalhes.

## 👨💻 Autor

**Hygor Martins**

- GitHub: [@hygorm10](https://github.com/hygorm10)

## 🙏 Agradecimentos

- [Spring Framework](https://spring.io/)
- [Bucket4j](https://github.com/bucket4j/bucket4j)
- [Redis](https://redis.io/)
- [Kotlin](https://kotlinlang.org/)

---

⭐ Se este projeto foi útil para você, considere dar uma estrela no GitHub!

**Happy Coding!** 🚀
