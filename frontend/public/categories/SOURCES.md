# Category covers

All eight WebP assets in this directory are used by `components/category-tile.tsx`.
Category images configured in the admin panel take precedence.

## Existing catalogue photographs

These covers were copied from the first published product with an image in the
corresponding category of the local Omega catalogue, then encoded as WebP:

- `holodilniki.webp`: `/api/v1/store/media/814d2084-4ed3-4e1e-8544-f12d668e3777`
- `stiralnye-mashiny.webp`: washing machine category product photograph.
- `televizory.webp`: television category product photograph.

See `data/demo-catalog` for catalogue source documentation.

## Generated category illustrations

Created with the built-in imagegen tool, then resized to 1000px and encoded as
WebP, quality 84. These are decorative category covers, not photographs of
specific inventory models.

`sushilnye-mashiny.webp` prompt:

> Create a photorealistic category cover for a home appliance shop. One modern white tumble dryer with a large glass circular door, front three-quarter view, fully visible, standing in a tasteful warm beige laundry room with subtle sage cabinetry, natural window light, editorial interior photography, realistic materials. Square composition with the appliance centered and comfortably inside the central 65% so it can crop to portrait or landscape cards. No text, labels, brand logos, people, watermarks. This is a dryer not a washing machine: dry fluffy towels visible in drum. Save project asset.

The following four prompts use this exact template, substituting SUBJECT:

> Photorealistic home appliance store category cover: SUBJECT. Real editorial interior photography, physically plausible materials, natural warm window light, no illustration. Square framing with all appliances comfortably inside the central 65%, enough space for flexible portrait or landscape crop. No text, brands, logos, watermarks or people.

- `kuhonnaya-tehnika.webp`: a built-in stainless steel electric oven below a sleek black induction cooktop in a warm beige contemporary kitchen with sage cabinetry, three-quarter view
- `morozilnye-kamery.webp`: a modern white chest freezer, lid slightly open revealing clean empty freezer baskets, in a tidy warm beige utility room
- `pylesosy.webp`: a modern unbranded cordless stick vacuum cleaner with a floor head, standing diagonally on an oak floor beside a beige sofa, full appliance visible
- `melkaya-bytovaya-tehnika.webp`: a coordinated stainless steel electric kettle, two-slot toaster and compact blender on a warm beige kitchen counter, sage wall and soft daylight
