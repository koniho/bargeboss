# Reusable watercraft models

The authoritative geometry and fixture registration live in
`tools/materials/WatercraftModels.java` and `WatercraftModelCatalog.java`.
Recipes here describe the standard barge, double-length barge and hero tug.
The OBJ/MTL files are portable editable geometry snapshots (Z up, flat palette,
no texture UVs). Java authoring sources plus the tracked study textures reproduce
the painted material bake. The tug snapshot is at
`docs/art-studies/tug-model-v7/model.obj`.

Barges support length 77.5–232.5 and beam 35–55. The central hold stretches;
end caps translate. Tires and selected fittings retain their size and count.
This does not yet parameterize cargo, collision geometry or gameplay missions.
The tug has a fixed 100 by 41 hull with adjustable superstructure height.

## Registration contract

Lights and cleats are model-owned XYZ attachments with stable IDs, parent,
normal and radius. Tug lamp and mooring constructors create their fixture and
registration together. Barge attachments originate in the same pose-guide
geometry and follow the model recipe. Never position effects by guessing from
exported pixels. Preserve IDs when changing geometry; regenerate coordinates.
All current parts are rigid children of `hull`. A future moving part must own its
attachments and apply the identical rigid transform to geometry and anchors.

`*-anchors.csv` contains model-space registration. The study's `anchors-64.csv`
adds normalized sprite UV coordinates for every real heading, using the same
camera, scale and pivot as the bake. Visibility remains unverified: projection
alone does not establish whether a fixture is occluded. Production registration
and accepted painted sprites are unchanged until a validated migration.

## Rebuild

After `./check.sh`, run `tools/materials/check.sh` with Java 17 on PATH, then:

```sh
java -Djava.awt.headless=true -cp build/materials:build/check com.bargeboss.game.WatercraftModelCatalog models/watercraft/barge-standard.properties models/watercraft/barge-standard.obj
java -Djava.awt.headless=true -cp build/materials:build/check com.bargeboss.game.WatercraftModelCatalog models/watercraft/barge-long.properties models/watercraft/barge-long.obj
java -Djava.awt.headless=true -cp build/materials:build/check com.bargeboss.game.TugModelStudy
```

`WatercraftCatalogCheck` checks original tug IDs, unique attachment identities,
unit normals, recipe transforms and proximity of light/cleat anchors to mesh
surfaces across standard, long and wide barge recipes and the tug. It also checks
all 2,752 tug heading records, opposite-heading symmetry and frame bounds.
The tug exporter refreshes `anchors.js` alongside CSVs so the preview overlay
uses the same model registration, with no hand-maintained screen positions.

Model-based exporters now share `WatercraftCamera`:35.264-degree elevation and
600-unit perspective distance, centered on the fixed waterline pivot. Bake,
projected anchors and light visibility use this camera. Orthographic output is
only an explicit comparison option; new watercraft inherit the same perspective.

## Separate long harbor tug

`long-harbor-tug.properties` selects the fixed 145x40 photo-reference model
through `WatercraftModelCatalog`. It is 45% longer than the hero at the same
world conversion (.55). Source: `LongHarborTugModels.java`; material exporter:
`LongHarborTugStudy.java`; independent fixture checks: `LongHarborTugCheck.java`.
See `docs/art-studies/long-harbor-tug-v1/README.md` for rebuild and acceptance
status. This is an offline authoring family; it is not a gameplay actor or a
replacement for the hero tug. Runtime VehicleCatalog integration requires art
and native validation first.
