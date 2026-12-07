# Contribuindo com o Control Access Simulator

> **Idioma / Language:** [English](CONTRIBUTING.md) | **Português (BR)**

Obrigado pelo interesse em contribuir com o **Control Access Simulator**!

## Reportando Problemas (Issues)

Ao abrir uma issue, procure incluir:
- Um título claro e a descrição do problema ou sugestão de melhoria.
- Passos para reproduzir (no caso de bugs), informando a marca simulada (`Control iD` ou `Hikvision`), payloads de requisição/resposta e logs relevantes.
- Informações do ambiente (sistema operacional, versão do Java e do Maven).

## Fluxo de Desenvolvimento

1. Faça um fork do repositório e crie uma branch a partir da `main`:
   ```bash
   git checkout -b feat/nome-da-funcionalidade
   ```
2. Garanta que o projeto compila e os testes passam:
   ```bash
   mvn test
   ```
3. Caso altere templates HTML ou classes do Tailwind, gere novamente o arquivo `src/main/resources/static/css/styles.css`:
   ```bash
   ./build-tailwind.sh
   ```
4. Mantenha commits objetivos e descritivos, evitando incluir arquivos gerados (`target/`, `db/`, `logs/`, `tailwindcss`).

## Pull Requests

- Referencie as issues relacionadas na descrição do PR.
- Sempre que aplicável, adicione testes unitários ou de integração para novas funcionalidades ou correções.
- Ao contribuir, você concorda que suas contribuições serão licenciadas sob a licença **AGPL-3.0** (veja [LICENSE](LICENSE)).
