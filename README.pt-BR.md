# Control Access Simulator (`ca-simulator`)

> **Idioma / Language:** [English](README.md) | **Português (BR)**

O **Control Access Simulator** é uma aplicação web em Spring Boot desenvolvida para ser um **simulador genérico de equipamentos de controle de acesso**. Ele permite que desenvolvedores e integradores testem integrações, APIs de dispositivos, fluxos de eventos e regras de autorização localmente, sem depender de hardware físico.

No momento, equipamentos **Control iD** e **Hikvision** são suportados para as **funcionalidades mais comuns**, com uma arquitetura preparada para expandir para novas marcas e modelos ao longo do tempo.

---

## Marcas e Modelos/Tipos de Equipamentos Suportados

Atualmente suportados em [`EquipmentBrand`](src/main/java/com/controlaccess/models/EquipmentBrand.java) e [`EquipmentType`](src/main/java/com/controlaccess/models/EquipmentType.java):

| Marca | Tipos / Modelos de Equipamento | Escopo |
| --- | --- | --- |
| **Control iD** (`CONTROL_ID`) | Catraca (`TURNSTILE`), Leitor Facial (`FACIAL_READER`) | Funcionalidades e APIs mais comuns |
| **Hikvision** (`HIKVISION`) | Catraca (`TURNSTILE`), Leitor Facial (`FACIAL_READER`) | Funcionalidades e APIs mais comuns |

---

## Principais Funcionalidades

- **Simulação Multimarcas**
  - **Control iD:** Simulação de login/sessão, gerenciamento genérico de objetos (usuários, grupos, regras de acesso, zonas de horário, intervalos), autorização remota de usuários, relatórios e eventos de acesso.
  - **Hikvision:** Autenticação, gerenciamento/simulação de pessoas, cartões, faces e digitais, simulação de portas, capacidades/status do dispositivo, assinatura de eventos e escuta de alarmes (*alarm listening*).
- **Dashboard Web de Gerenciamento:** Construído com Thymeleaf e Tailwind CSS, executado na porta `6000`.
- **Ciclo de Vida e Isolamento de Equipamentos:** Cadastro, edição, importação/exportação via CSV e gerenciamento de schemas de banco e estado por equipamento.
- **Proxy HTTP e Logs por Equipamento:** Inspeção e registro de requisições enviadas aos dispositivos simulados.
- **Motor de Scripts Groovy:** Execução de scripts Groovy em tempo de execução com acesso ao `ApplicationContext` do Spring (`context`), `out` e `log` (veja [`scripts-groovy/exemplo_evento_acesso_aleatorio.groovy`](scripts-groovy/exemplo_evento_acesso_aleatorio.groovy)).

---

## Stack Tecnológica

- **Java 17**
- **Spring Boot 3.2.3** (Web, Data JPA, Validation, Thymeleaf + Layout Dialect)
- **HSQLDB** (banco em arquivo em `db/simulatorDB`)
- **Tailwind CSS** (CLI standalone via `build-tailwind.sh`)
- **Apache Groovy 4.0.24**
- **Playwright 1.49.0** e **JUnit 5** (testes unitários, de integração e E2E)

---

## Como Executar

### Pré-requisitos

- **JDK 17+**
- **Apache Maven 3.8+**

### Rodando a Aplicação

1. Clone o repositório:
   ```bash
   git clone https://github.com/WalterMourao/ca-simulator.git
   cd ca-simulator
   ```

2. Inicie a aplicação com o Maven:
   ```bash
   mvn spring-boot:run
   ```

3. Acesse no navegador:
   ```
   http://localhost:6000
   ```

> **Observação:** Na primeira execução, o HSQLDB criará os arquivos locais de banco de dados em `db/simulatorDB` (pasta ignorada pelo Git).

### Recompilando o Tailwind CSS (Opcional)

Caso altere templates Thymeleaf ou classes CSS, recompile o CSS usando o script standalone da CLI do Tailwind (Linux x64):

```bash
./build-tailwind.sh
```

---

## Executando os Testes

Execute a suíte de testes com o Maven:

```bash
mvn test
```

> **Observação:** Os testes ponta a ponta (E2E) em `src/test/java/com/controlaccess/e2e/` utilizam Playwright e podem exigir a instalação prévia dos binários de navegador do Playwright na máquina.

---

## Estrutura do Projeto

```text
.
├── build-tailwind.sh          # Script de build do Tailwind CSS standalone
├── pom.xml                    # Configuração Maven (Java 17 / Spring Boot 3.2.3)
├── scripts-groovy/            # Scripts Groovy de exemplo para execução no simulador
├── src/
│   ├── main/java/com/controlaccess/
│   │   ├── config/            # Configurações Spring, WebMVC, scheduler e schemas
│   │   ├── controllers/       # Controllers da UI web e simulação por marca
│   │   ├── dto/               # DTOs (Control iD, Hikvision e UI)
│   │   ├── interceptors/      # Interceptadores de sessão, auth e log de equipamentos
│   │   ├── models/            # Entidades JPA e modelos de domínio
│   │   ├── proxy/             # Suporte a proxy de equipamentos
│   │   ├── repositories/      # Repositórios Spring Data e por schema
│   │   └── services/          # Motor de simulação, Groovy, CSV e serviços por marca
│   ├── main/resources/
│   │   ├── application.properties
│   │   └── templates/         # Templates HTML Thymeleaf
│   └── test/                  # Testes unitários, de integração e E2E (Playwright)
└── tailwind.config.js         # Configuração do Tailwind CSS
```

---

## Contribuindo

Contribuições são muito bem-vindas! Leia [CONTRIBUTING.pt-BR.md](CONTRIBUTING.pt-BR.md) ([English](CONTRIBUTING.md)) antes de enviar um Pull Request.

## Licença

Este projeto está licenciado sob a **GNU Affero General Public License v3.0 (AGPL-3.0)** — consulte o arquivo [LICENSE](LICENSE) para mais detalhes.
