# Contributing to Control Access Simulator

> **Language / Idioma:** **English** | [Português (BR)](CONTRIBUTING.pt-BR.md)

Thank you for your interest in contributing to **Control Access Simulator**!

## Reporting Issues

When opening an issue, please include:
- A clear title and description of the problem or feature request.
- Steps to reproduce (for bugs), including simulated brand (`Control iD` or `Hikvision`), request/response payloads, and relevant logs.
- Your environment details (OS, Java version, Maven version).

## Development Workflow

1. Fork the repository and create a branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```
2. Make sure the project compiles and tests pass:
   ```bash
   mvn test
   ```
3. If you change HTML templates or Tailwind classes, regenerate `src/main/resources/static/css/styles.css`:
   ```bash
   ./build-tailwind.sh
   ```
4. Keep commits focused and descriptive, and avoid committing generated files (`target/`, `db/`, `logs/`, `tailwindcss`).

## Pull Requests

- Reference any related issues in the PR description.
- Include unit or integration tests for new features or bug fixes whenever applicable.
- By contributing, you agree that your contributions will be licensed under the **AGPL-3.0** license (see [LICENSE](LICENSE)).
