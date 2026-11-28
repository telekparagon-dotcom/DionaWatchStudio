# Diona Watch Studio — Android starter project

Version 0.1.0 is the first editor prototype. It is an Android/Kotlin app (min Android 8.0, target Android 15) with:

- analog dial preview;
- import of a photo/image background;
- hand color selection;
- optional numerals and seconds hand;
- export of a 240×296 PNG to Pictures/Diona Watch Studio.

## Important limitation
This build does **not** yet create a Diona/WearFit Pro `.bin` file and does **not** send a dial to the watch. The proprietary container and Bluetooth transfer protocol must be confirmed first. The supplied `11431_dial.bin` is retained as a reverse-engineering reference; do not flash experimental files to the watch.

## Open in Android Studio
Open this folder as a project. Use JDK 17 and install Android SDK Platform 35. Android Studio/Gradle will download the Android Gradle Plugin and Kotlin plugin. Build > Build Bundle(s) / APK(s) > Build APK(s).

## Known next steps
1. Decode and map the `WF` binary container using the reference dial.
2. Match generated art to the watch's actual asset format and animation model.
3. Validate Bluetooth transfer compatibility with Diona ET3 before enabling upload.
4. Add configurable hand geometry, dial numerals, indices, and live clock preview.
