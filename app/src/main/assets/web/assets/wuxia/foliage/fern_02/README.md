# Fern 02

Source: [Poly Haven Fern 02](https://polyhaven.com/a/fern_02).
Authors: Rico Cilliers (modeling), Rob Tuytel (scanning).
License: [CC0](https://polyhaven.com/license).

The existing 1K glTF/JPEG package declares `alphaMode: MASK`, but the JPEG
albedo cannot supply alpha. `wuxia-assets.ts` loads the official, matching UV
alpha separately; `wuxia-world.ts` binds it as the shared fern `alphaMap` in
linear space. The original geometry, albedo, normal and ARM remain intact.

Added 2026-10-03:

- File: `textures/fern_02_alpha_1k.png`
- Download: https://dl.polyhaven.org/file/ph-assets/Models/png/1k/fern_02/fern_02_alpha_1k.png
- Metadata: https://api.polyhaven.com/files/fern_02
- Resolution: 1024 × 1024
- Bytes: 114589
- MD5: `1421e5e36946c23a7ddcc907de89025c`

The fern is used only when both its GLTF and alpha load. Loading, cancellation
and disposal keep the mask in the ordinary asset texture ownership list.
