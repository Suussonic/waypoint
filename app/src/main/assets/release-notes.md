# Waypoint 2.8.1

This update adds English and French language selection, an in-app navigation voice volume slider, and clearer speed-limit notes.

## Choose English or French in Settings

- Switch between **English** and **Français** in Settings using Android’s native per-app language support.
- Your language stays saved across restarts and compatible in-place updates without an account or network service; uninstalling or clearing app data resets it.
- French resources cover Settings, 3D cursor options, map controls, search, the world catalogue, saved places, quests, **Your journey**, onboarding, offline maps, nearby places, transit planning, route previews, feedback links, update dialogs and Android Auto strings. Some sensor, error and notification messages, release notes and provider-supplied names or route text can still appear in English.

## Adjust navigation voice volume separately

- A saved **Voice volume** slider in Settings adjusts processed synthesized speech and recorded guidance clips from 0% to 100% in 10% steps without changing music or device volume.
- Plain Android text-to-speech, used for standard instructions and fallback speech, does not yet support this slider.
- Car guidance on the phone continues to show your current speed and the posted limit wherever OpenStreetMap provides a usable `maxspeed` tag.

## Credits for the features

Thank you to **Suussonic**, who opened [PR #99](https://github.com/the-geeky-couldron/waypoint/pull/99) for English/French localization and [PR #108](https://github.com/the-geeky-couldron/waypoint/pull/108) for the in-app navigation voice volume control.

Compatible updates preserve saved places, quests and settings.
