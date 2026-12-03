# In-game model trial

User requested a build using the updated tug and barge models on the development
phone. Use tug-model-v7 and barge-model-v5, with their fixed waterline pivots,
64 true headings, and existing world hull dimensions. Keep the experiment on
codex/model-vessel-phone rather than changing the accepted art on main.

InstallModelVessels copies the shaded renders into 192-square frame packs, derives
matching glows, uses the existing independent shadow masks, and builds the current
four-direction lighting masks from authored geometric normals and emission maps.
GenerateOcclusionMasks refreshes solid-interior and waterline support. No new
image generation, bitmap rotation, or fabricated intermediate poses.
