# Licensing and provenance review

## Recommendation, not a grant

Recommend MIT for project-owned code if all owners confirm permissive redistribution and the maintainer wants a simple permissive license. MIT requires preservation of its copyright/license notice: https://choosealicense.com/licenses/mit/. Apache-2.0 is an alternative if an explicit patent grant and its additional notice obligations are desired: https://www.apache.org/licenses/LICENSE-2.0. No LICENSE file or package license declaration has been added. Confirm actual copyright holders, contributor/employer/institution obligations and authority to license before selecting either.

## Evidence and unresolved rights

DEPENDENCY_LICENSES.csv records exact locked npm packages and declared metadata; JVM_DEPENDENCIES.csv lists direct Scala build dependencies. These are inventories, not legal clearance. Resolve missing/nonstandard metadata and preserve actual LICENSE/NOTICE texts. Complete JVM transitive inventory from the release runtime jars/POMs before binary distribution. THIRD_PARTY_NOTICES.md is deliberately marked incomplete.

ASSET_PROVENANCE.csv records local image/vector/font paths and SHA-256 hashes. No author/source/permission records were supplied for these assets. Supply the author, source URL or original creation evidence, license and required attribution for each, including favicon, icon sheet, folded-note branding and Cozy illustrations. Replace or exclude any uncleared asset before publication. Do not assume template icons or generated-looking SVGs are original.

Theme CSS uses system/font-family fallbacks including Inter, Noto and platform fonts. The asset inventory identifies any actual bundled font files; a CSS reference is not a license to redistribute a font. Review any future bundled font independently.

Project ownership approval, asset permissions and a complete applicable third-party notice bundle remain publication blockers. This review does not establish permission for copied reference/template code.

Locked npm metadata declares 83 MIT, 22 Apache-2.0, 2 ISC, 24 MPL-2.0 and 1 BSD-3-Clause entries. These counts include platform/transitive entries, not just runtime packages. Review the actual texts and applicable distribution obligations, particularly MPL-2.0 entries; do not mark the tree uniformly MIT. Inline SVG/icon/illustration code also requires provenance review alongside the 15 inventoried asset files.
