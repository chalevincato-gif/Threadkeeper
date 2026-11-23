# Threadkeeper 线记

Threadkeeper connects commitments, dependencies, time-aware planning, follow-ups, focus sessions and personal organisation. The original React application includes English and Chinese interfaces and Cozy Dark, Sage Study and Clear System themes.

**v0.1.0-beta is an unreleased beta candidate.** Source publication requires the ownership and third-party rights clearances in [publication preparation](docs/PUBLICATION.md). Browser and Linux deployment checks remain open; this is not a production-readiness claim.

## Development

Use JDK 21, sbt 1.10.11, Node.js 24/npm and PostgreSQL 18. Follow [installation](docs/INSTALLATION.md) using a new isolated database and a restricted runtime role. Serve the original application and its authentication/API routes on the same HTTPS origin.

- [Installation](docs/INSTALLATION.md)
- [Architecture](docs/ARCHITECTURE_OVERVIEW.md)
- [API and authentication](docs/API_OVERVIEW.md)
- [User guide](docs/USER_GUIDE.md)
- [Deployment and remaining verification](docs/DEPLOYMENT.md)
- [Privacy](docs/PRIVACY.md) and [security](SECURITY.md)
- [Changelog](CHANGELOG.md) and [beta release notes](docs/RELEASE_NOTES_v0.1.0-beta.md)

## Checks

Frontend: `npm ci`, `npm run typecheck`, `npm run lint`, `npm test`, `npm run build` from frontend/. Backend: `sbt -J-Xss8m compile 'Test / compile'`; execute IOApp checks explicitly as listed in .github/workflows/ci.yml. Database checks require their own disposable cluster and never target an existing user database.

Only frontend/dist and the Scala runtime belong to the application release. The separate static demonstration is retained locally, excluded from the publication manifest and not built by product CI.

## Licensing

No project license has been granted yet. See [rights review](docs/LICENSING_REVIEW.md) and [third-party notice status](THIRD_PARTY_NOTICES.md). Do not interpret repository preparation as permission to redistribute third-party artwork or contributed code.
