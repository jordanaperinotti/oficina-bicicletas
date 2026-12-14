# Oficina de Bicicletas — Pedal Certo

Aplicação de console em Java 17 para controlar clientes, bicicletas, mecânicos, ordens de serviço e estoque de peças. Os dados são carregados ao iniciar e gravados em arquivos CSV na pasta `data`, com `;` como separador.

O programa cria a pasta `data` e os CSVs necessários ao salvar. Para manter os dados, não remova essa pasta. Datas são digitadas/exibidas como `dd/mm/aaaa` e gravadas nos CSVs como `aaaa-mm-dd` (ISO); números decimais são gravados com ponto.

O `main` cria o `FileManager` e carrega os dados antes de iniciar o menu. O `MenuView` usa as listas carregadas e pede ao `FileManager` para salvar após as alterações.

## Dados de demonstração

Os nove CSVs de [data/](data/) contêm dados fictícios para a apresentação. Há quatro ordens no histórico de cada cliente, duas ordens para cada status, duas peças com estoque baixo e ordens com saldo pendente. Para testar o histórico, use o CPF `000.000.000-01`.

Execute o programa a partir da raiz do projeto para carregar esses dados. O programa salva as alterações na própria pasta `data`.

As consultas de atraso e prazo próximo usam a data do computador. De 14 a 20/12/2026, os prazos de [orders.csv](data/orders.csv) dão pelo menos dois resultados em cada uma dessas consultas.

## Testes

Os testes não usam biblioteca externa. A partir da raiz do projeto:

```bash
javac -encoding UTF-8 -d out-test $(find src test -name '*.java')
java -cp out-test DomainTests
```

Os comandos acima são para bash ou zsh. No PowerShell, troque a lista de arquivos por `(Get-ChildItem -Recurse src,test -Filter *.java).FullName`.

## Diagrama de classes

![Diagrama de classes](docs/class-diagram.png)

- Versão editável: [docs/class-diagram.html](docs/class-diagram.html).
- Editor: [digstdio](https://fernandohaeser.github.io/diagram-studio/#/app)

## Modelagem proposta (inicial)

### Herança

```text
             Person (abstrata)
              /          \
         Customer      Mechanic
```

`Person` concentra os dados comuns (nome e telefone). `Customer` acrescenta CPF e endereço; `Mechanic` acrescenta matrícula e salário.

### Associações e responsabilidades

- Um `Customer` pode ter várias bicicletas; cada `Bicycle` cadastrada pertence a um cliente.
- Uma `ServiceOrder` registra a bicicleta atendida, o mecânico responsável, a descrição, as datas, o status, a mão de obra e as peças utilizadas.
- `ServiceStatus` enumera os estados: `OPEN`, `IN_PROGRESS`, `WAITING_FOR_PART`, `UNDER_REVIEW_AND_TESTING`, `WAITING_FOR_PICKUP` e `COMPLETED`.
- `Service` representa cada serviço realizado (revisão, troca de freio etc.), com descrição e valor da mão de obra. Uma `ServiceOrder` tem um ou mais serviços, e a mão de obra da ordem é a soma deles.
- `Part` representa um item e sua quantidade na ordem de serviço.
- `PartStock` controla o estoque de cada peça (quantidade disponível, preço e `Supplier`). A baixa (`withdraw`) valida o saldo e devolve um `Part` pronto para ser adicionado à ordem.
- `Supplier` guarda os dados dos fornecedores de peças.
- `Payment` registra valor, data e forma de pagamento (`PaymentMethod`). A ordem rejeita pagamentos que excedam o saldo restante.
- `Appointment` registra a data e as observações de um agendamento relacionado a uma bicicleta.
- `ServiceHistory` mantém o histórico de ordens de uma bicicleta e informa o último mecânico que a atendeu.
- `Calculable` é implementada por `ServiceOrder`, que calcula a mão de obra dos serviços mais o valor das peças, e por `PartStock`, que calcula o valor parado em estoque.
- `Model` será extraída em uma próxima etapa. Por enquanto, a bicicleta guarda marca e modelo como textos.

## Funcionalidades disponíveis

- Cadastro e listagem de clientes, mecânicos e bicicletas. CPF, matrícula e número do quadro são usados para evitar duplicidades.
- Abertura de ordem com prazo inicial de cinco dias e ao menos um serviço; a atribuição prioriza o último mecânico da bicicleta se estiver livre e, caso contrário, seleciona outro mecânico livre.
- Atualização de status e prazo, baixa de peças do estoque e cálculo de mão de obra mais peças. Uma ordem só é finalizada quando não há saldo pendente.
- Consultas por histórico do cliente, status, atrasos, prazos próximos, estoque baixo, ordens aguardando retirada e saldos pendentes.
- Detalhe de uma ordem (opção 14): descrição, datas, serviços, peças, pagamentos, total pago e saldo.
- Lista única de pessoas cadastradas, que usa `getRole` de forma polimórfica; contato do fornecedor na consulta de estoque baixo.
- Exceções de regra de negócio tratadas no menu para que erros como falta de estoque ou de mecânico não encerrem o programa.
- CSVs separados para clientes, mecânicos, bicicletas, estoque, ordens e itens de serviço/peças. As ordens são reabertas ligadas às mesmas bicicletas e mecânicos após o carregamento.
- A leitura confere cabeçalhos, quantidade de campos, tipos, identificadores repetidos e referências; ignora linhas inválidas com aviso, sem deixar relações apontarem para registros inexistentes. Quando algo é ignorado, os arquivos originais são copiados para `data/backup-<data e hora>`. O ponto e vírgula separa colunas, então não pode ser usado dentro dos campos digitados.

Pagamentos são registrados em "Atualizar ordem" e gravados em `payments.csv`. Agendamentos são criados e listados na opção 13 e gravados em `appointments.csv`, que é opcional ao abrir.
