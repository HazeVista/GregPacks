# Changelog

## 0.2.5

### Happy New Year! This update is mostly bug fixes and QoL improvements.

- fixed batteries in discharge mode being drained while an OmniPack is placed as a block
- maintenance module now uses tools from the toolbelt
- feeding module now returns containers
- fixed curios dependency
- void and magnet pattern lines now fit up to 128 characters
- fixed omnipack gaining 4x energy when charged by chargers, battery buffers or batteries

## 0.2.4

- pressing B now closes the inventory as well
- added client config option to swap which side buttons are on
- improved crafting module interactions with EMI to be smoother, fixed known related bugs
- added in game client config menu, with default keybind to open the menu set to Alt + B
- middle clicking or pressing "S" over an inventory in the backpack will sort that inventory
- rebinding toolbelt key to mouse buttons no longer has weird interactions
- shift clicking now prioritizes open module UIs over the backpack
- magnet prioritizes omnipack on item pickup
- added multiple sorting modes to the button, right click it to cycle modes (mod ID, alphabetical, quantity)
- added a slot locking button, and slot locking can also be toggled with L
- adjusted jetpack II values
- as always, more configs!
- scrolling over a stack of items will transfer items from the stack, shift scroll for full stack, ctrl scroll for all
  items (can be turned off in client configs)

## 0.2.3

- upgrade modules now update the omnipack properly while its a block entity
- scrollbar and other features are now much smoother to use
- added new recipe condition to transfer OmniPack nbt in machine recipes. add .recipeConditions ("gregpacks:copy_nbt")
- oversize module now hidden while TFC isn't present
- primitive pack now allowed in curios slot
- toolbelt now can fill recipes from EMI and will return the tools to your belt afterwards
- added configurable particles and sound to the jetpack
- implemented our own sorting button in the GUI
- UI scaling can now be changed in gregpacks_client.yaml
- autoswap on the toolbelt is now called autoreplace, and autoswap now swaps to the type of tool best suited for the
  block you're mining
- added an NBT limit to prevent chunk bans
- fixed a handful of other small bugs that came up in testing
- other significant optimizations

## 0.2.2

- fixed bugs related to the OmniPack being in-world and not in player inventory
- module button icons no longer shift by a few pixels when the button is clicked
- exposed IItemHandler to support GTCEu Terminals pulling items from OmniPacks
- Open OmniPack keybind now works while the OmniPack is in the player inventory or back slot as well

## 0.2.1

- added a creative tab
- restricted "huge" items in TFC compat, only allowed with a new "Oversize Module"
- other small TFC compat tweaks
- added a Primitive OmniPack that's by default off. No fluid or energy storage, and it only has 4 upgrade slots.
- left clicking while over a tool slot in the wheel will make it change tools; no longer requires the player to release
  the key
- changed placement sound and added pickup sounds
- added a general blacklist tag "gregpacks:backpack_not_allowed"
- feeding module now applies status effects from food properly
- disallowed omnipacks from cosmetic slots
- added the "replace:" toggle to the stonecutter module
- other small bug fixes and feature tweaks
- more configs, as always

## 0.2.0

- added stonecutter module
- added simple priority UI to feeding module (will be improved soon)
- various UI improvements
- TerraFirmaCraft compatibility
- added exclusion zones to prevent J/EMI overlap
- refactored/reorganized a bunch of files to make things feel less cluttered
- fixed recipe parsing error
