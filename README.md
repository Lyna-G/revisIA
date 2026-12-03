# 🎓 RévisIA

**L'IA propose, l'enseignant décide.**

L'enseignant dépose un cours PDF, l'IA génère un quiz, l'enseignant le corrige puis le publie.
L'étudiant passe le quiz, reçoit sa note et peut demander à l'IA d'expliquer ses erreurs.

## Architecture

```mermaid
flowchart LR
    A[Angular :4200] --> G[Gateway :8080]
    G --> U[user-service]
    G --> C[course-service]
    G --> Q[quiz-service]
    Q -- REST --> C
    Q -- gRPC --> AI[ai-service]
    AI --> GEM[Gemini]
    E[Eureka :8761] -.- G
    CF[Config :8888] -.- G
```

- **Services techniques** : discovery (Eureka), config, gateway
- **Services métier** : user, course, quiz, ai
- **Protocoles** : REST, gRPC (quiz ↔ ai), GraphQL (tableau de bord)
- **Base de données** : PostgreSQL (une base par service)

## Technologies

Spring Boot 4 · Spring Cloud · Angular · PostgreSQL · Google Gemini

## Lancer le projet

```bash
# Backend (dans l'ordre) : discovery, config, gateway, user, course, ai, quiz
cd backend/<service> && mvn spring-boot:run

# Frontend
cd frontend && npm install && ng serve
```

L'ai-service a besoin de la variable d'environnement `GEMINI_API_KEY`.

## Comptes de démo

- Enseignant : `prof@revisia.com` / `password`
- Étudiants : `etudiant1@revisia.com` … `etudiant30@revisia.com` / `password`