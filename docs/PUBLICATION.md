# Publication preparation ? v0.1.0-beta

No repository, remote, commit, tag, release or deployment was created. This directory has no Git metadata. The candidate source allowlist is publication-manifest.txt; it is not permission to publish files whose rights remain unresolved.

## Manifest

Includes original frontend source/configuration and lockfile, Scala source/build files, backend scripts and example configuration, deployment templates, GitHub CI, product documentation, release notes and rights inventories. Excludes all .verification directories, tools/caches, target/node_modules/dist outputs, backups, private environment files and keys, internal completion/preparation narratives, and the separate demo HTML/config/source/test/documentation. These excluded files remain locally intact. No application architecture or source implementation changed.

The separate demo is no longer in npm build/test commands or release CI. frontend/dist is the sole frontend release output. Product tests are listed explicitly to avoid accidentally running the independent demo contract test.

## Actual outstanding publication gates

- Confirm ownership and authority to license project/contributed/template-derived code; approve the license holder/name and terms. MIT is only a recommendation, not an applied license.
- Clear all unconfirmed asset rights and assemble applicable dependency license/NOTICE texts. See LICENSING_REVIEW.md and THIRD_PARTY_NOTICES.md.
- Configure and test a private vulnerability reporting channel before public repository publication.
- Review the exact staged source allowlist and secret scan results before pushing; no historical Git content was available to review here.

Browser and Linux service/proxy/production-backup acceptance remain open in DEPLOYMENT.md. They block production-readiness claims and service deployment; a source-only beta must disclose them. The new workflow has not run on GitHub; do not claim a green CI badge. Operators must configure their privacy notice before operating a public service.

## Eventual publication commands ? DO NOT RUN until gates are cleared

Run from the project root in PowerShell. Replace YOUR-OWNER only after choosing the destination; these commands are intentionally not executed during preparation.

```powershell
git init -b main
git add --pathspec-from-file=docs/publication-manifest.txt
git diff --cached --check
git diff --cached --stat
git diff --cached
# Run your approved secret scanner against this exact staged content.
# After ownership approval, create the approved LICENSE and complete notices,
# regenerate/review the manifest, and explicitly stage the approved license.
git add -- LICENSE THIRD_PARTY_NOTICES.md
git commit -m "Prepare Threadkeeper v0.1.0-beta"
gh repo create YOUR-OWNER/Threadkeeper --public --source=. --remote=origin
git push -u origin main
# Wait for CI success and close/explicitly disclose all release gates first.
git tag -a v0.1.0-beta -m "Threadkeeper v0.1.0-beta"
git push origin v0.1.0-beta
gh release create v0.1.0-beta --prerelease --title "Threadkeeper v0.1.0-beta" --notes-file docs/RELEASE_NOTES_v0.1.0-beta.md
```

## Release checklist

- [ ] Ownership/license and all asset/dependency notices cleared.
- [ ] Manifest, staged diff and secret scan approved; private reporting enabled.
- [ ] CI passes on the exact release commit; release notes retain accurate limitations.
- [ ] Browser/Linux acceptance completed before any production-ready claim or deployment.
- [ ] Explicit owner approval to publish obtained; only then commit/push/tag/release.
