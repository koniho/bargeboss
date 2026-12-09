# Boat callout face

Comic Book Bold Italic by Neale Davidson / Pixel Sagas, from the user-supplied
`~/Downloads/Comic-Book-Bold-Italic.zip` (December 8, 2026). The original OTF is
153,604 bytes. Only the requested Bold Italic face is retained, with the archive's
unmodified LICENSE.txt. The bundled terms permit software embedding, require a
separate license for commercial use, and restrict standalone font redistribution.
No commercial-license receipt was supplied with this archive.

Boat speech uses generated shared Java outlines, including counters and authored
italic geometry. Native hosts do not load fonts or select typography. HUD, radio
and menu text retain their existing faces. The font joins Lettering's existing
128-entry bounded text-layer cache.

Regenerate from the retained source:

```
javac -d build/font-tool tools/GenerateUiFont.java
java -Djava.awt.headless=true -cp build/font-tool GenerateUiFont assets/fonts/comic-book/ComicBook-BoldItalic.otf core/com/bargeboss/game/BoatGlyphs.java BoatGlyphs 'Comic Book Bold Italic (Pixel Sagas; see assets/fonts/comic-book/LICENSE.txt)' 0 1 true
```
