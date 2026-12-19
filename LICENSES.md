# Credits

Original code, shader materials, scenery, villagers, creatures, interface and synthesized sound in this rewrite are covered by the project [license](LICENSE). Fonts come from the Android system.

The player uses the [repository-supplied GLB](app/src/main/assets/characters/rudeus.glb). The binary's embedded metadata credits [pamogss](https://sketchfab.com/pamogss) for [Rudeus Greyrat - Mushoku Tensei](https://sketchfab.com/3d-models/rudeus-greyrat-mushoku-tensei-c6769b0bed5d4a8c913e64a573187a60) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The original binary is packaged intact. The game changes the pose, animation, lighting, bone palette and scale at runtime. See the [bundled attribution](app/src/main/assets/characters/ASSET_CREDITS.txt).

The previous asset note named a different Sketchfab model. The credits above follow the actual binary used here. This is a private fan prototype. The model metadata does not establish rights to the underlying franchise. Review those rights before external distribution.

The three atlas cards in app/src/main/assets/atlas use AI-generated concept illustrations made during development. Expedition models and effects use procedural geometry.

## Steel and Flame materials

[Poly Haven assets](https://polyhaven.com/license) are licensed under CC0 1.0.
The albedo and OpenGL normal maps in `surfaces/` are the original WebP conversions from
[the-lost-storm, public/textures/half](https://github.com/marginsystems/the-lost-storm/tree/0ab89143231783879660eaf09548554e338bc5bd/public/textures/half).
See [the upstream credit list](https://github.com/marginsystems/the-lost-storm/blob/0ab89143231783879660eaf09548554e338bc5bd/ASSETS.md).

- [withered_grass](https://polyhaven.com/a/withered_grass) by Charlotte Baglioni (`meadow`)
- [cobblestone_floor_08](https://polyhaven.com/a/cobblestone_floor_08) by Rob Tuytel (`cobble`)
- [lichen_rock](https://polyhaven.com/a/lichen_rock) by Rico Cilliers (`lichen_rock`)
- [castle_wall_slates](https://polyhaven.com/a/castle_wall_slates) by Rob Tuytel (`castle_wall`)
- [old_planks_02](https://polyhaven.com/a/old_planks_02) by Rob Tuytel (`planks`)
- [roof_slates_02](https://polyhaven.com/a/roof_slates_02) by Rob Tuytel (`slates`)
- [bark_brown_02](https://polyhaven.com/a/bark_brown_02) by Rob Tuytel (`bark`)
- [mixed_stone_tiles](https://polyhaven.com/a/mixed_stone_tiles) by Dimitrios Savva (`old_tiles`)

The sky texture is an sRGB JPEG conversion of [Kloofendal 48d Partly Cloudy (Pure Sky)](https://polyhaven.com/a/kloofendal_48d_partly_cloudy_puresky) by Greg Zaal and Jarod Guest, also CC0. [Source HDR in RCForge](https://github.com/adithya-s-k/RCForge/tree/560365528303906b1db96b312e90ffcebbe2da08/public/scenery).

## Сияние · 1.9.1

- [MakeHuman hm08](https://github.com/makehumancommunity/makehuman/blob/master/makehuman/data/3dobjs/base.obj) head geometry, CC0 1.0. Two reduced levels of detail, custom styling, skin shading, clothing and proportions.
- [Fox](https://github.com/KhronosGroup/glTF-Sample-Assets/tree/main/Models/Fox) by PixelMannen (CC0), animation and rigging by tomkranis, glTF conversion by @AsoboStudio and @scurest ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)). The runtime uses baked vertex frames and new palettes. [Full credits and source identifiers in the APK](app/src/main/assets/characters/ASSET_CREDITS.txt).
- The twelve school symbols in `atlas/elements.png` were generated with AI for this update. The score, animated elemental masks and their generators were made for this game.
