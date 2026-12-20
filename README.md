# Entregas API — projeto do desafio

Spring Boot 3.4, Java 17, arquitetura hexagonal simplificada
(`domain`, `application`, `adapter/in`, `adapter/out`), H2 em memória.

Endpoints existentes:
- `POST /entregas` — cria (JSON: `cliente`, `volumes`, `total`)
- `GET /entregas` — lista com volumes
- `GET /entregas/{id}` — consulta com volumes; 404 se não existir
- `POST /entregas/{id}/aprovar` — aprova; 404 se não existir

Rodar: `mvn test` (testes) ou `mvn spring-boot:run` (porta 8080).

## Listagem paginada

Para limitar o trabalho em bases grandes, use `GET /entregas?page=0&size=50`.
A resposta continua sendo uma lista de entregas com todos os volumes, ordenada
por ID. As páginas começam em zero; `page` padrão é 0 e `size` padrão é 50
(máximo 100). Parâmetros inválidos retornam `400`; uma página além do fim
retorna `[]`. Uma página com menos itens que `size` indica o fim da listagem;
se vier cheia, consulte a próxima página. Alterações simultâneas podem afetar
os resultados entre requisições.

Sem `page` ou `size`, o endpoint continua retornando todas as entregas, por
compatibilidade, e seu custo cresce com o volume de dados.

## Idempotência na criação

`POST /entregas` aceita o cabeçalho opcional `Idempotency-Key`. Para o mesmo
valor exato de `cliente` e da chave, por até 24 horas desde a criação, a API
retorna a entrega existente no estado atual, mesmo que o corpo seja diferente.
Após esse prazo, uma nova entrega é criada e inicia outra janela. Sem o
cabeçalho, cada requisição cria uma entrega, como antes. Ambas as respostas
mantêm o status `201`. Chaves vazias ou maiores que 255 caracteres, e clientes
vazios ou maiores que 255 caracteres quando há chave, recebem `400`.

```text
HTTP / Idempotency-Key
         |
         v
adapter/in: EntregaController
         |
         v
application: CriarEntregaService
         |                     |
         v                     v
domain: EntregaRepository   EntregaIdempotenciaRepository (porta)
         |                     |
         v                     v
adapter/out: JPA          JPA: chave única (cliente, chave),
                          bloqueio e transação de entrega + chave
```

Uma restrição única e o bloqueio da chave existente evitam duplicações em
requisições concorrentes; a entrega e a chave são gravadas atomicamente.
O banco configurado é H2 em memória: reiniciar a aplicação apaga entregas e
chaves. Para preservar a garantia após reinícios ou entre instâncias, é
necessário usar um banco persistente compartilhado. O campo `cliente` é apenas
um identificador informado no corpo, não uma identidade autenticada.

## Cancelamento concorrente

O serviço `CancelarEntregaService` bloqueia a linha da entrega até o fim da
transação. Um segundo cancelamento da mesma entrega aguarda e, ao encontrar
o estado `CANCELADO`, retorna sem outro estorno. Entregas distintas podem ser
canceladas em paralelo. Não há endpoint HTTP de cancelamento neste projeto.

O bloqueio evita a corrida entre instâncias que compartilham o banco, mas
requisições para a mesma entrega podem aguardar ou falhar por timeout de
bloqueio; a transação deve permanecer curta. No modelo atual, o estorno é
apenas um contador gravado na mesma transação. Uma chamada externa de pagamento
exigiria também idempotência no provedor e tratamento de falhas, como outbox;
o bloqueio do banco sozinho não garantiria estorno externo único. O H2 em
memória não preserva dados após reinício e não é compartilhado entre instâncias.
