GO PAKPAK LEARN - World 4 Gameplay Fixes

Only GPLWordQuestActivity.kt is included.
The patch fixes:
1. Slot filling in strict reading order (top-to-bottom, left-to-right), independent of the selected tile's source word.
2. Hyphens are auto-filled, locked, and removed from the selectable letter bank.
3. Automatic locked-letter count: 8 letters=3; 9-10=4; 11+=5. Shorter answers retain the prior hint counts (3-5=1; 6-7=2).
4. Fixed hyphen slots are included in answer completion and answer assembly.

No vocabulary/data, World 1-3, World 5, or progression logic is intentionally changed.
This Activity includes the already-confirmed ProgressBar compile fix from the successful World 5 build.
Backup your current GPLWordQuestActivity.kt before replacing it.
