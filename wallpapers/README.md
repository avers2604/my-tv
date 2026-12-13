# My TV Wallpapers

Approved pack 1.0: Nature (3 images) and Liquid Glass (1 image). The JPEG binaries have been prepared separately but are **not yet uploaded to GitHub**. See catalog.pending.json for exact filenames, dimensions, sizes and SHA-256. Do not serve the pending catalog in the launcher.

## Import
Extract My_TV_Wallpapers_1.0.zip into the repository root on the design/pure-ambient branch. It contains wallpapers/manifest.json and all twelve JPEGs under wallpapers/. Verify all SHA-256 hashes against the pending catalog, then commit the files and remove catalog.pending.json. No token or network connection is needed to validate the pack locally. Use GitHub Desktop or an authenticated git client to commit/push. Keep assets outside the APK. 

## Gallery contract
Use the active manifest.json only after verifying that all paths exist, serve the selected resolution with a size cap and SHA-256 verification. Local cache, no compulsory download, choose 720p in Lite. 1080p and 2160p are upscaled from 1672x941 AI-generated originals. No Apple assets. Petersburg, Space, Cozy and Minimal are planned only. Gallery implementation is not part of this catalog commit. For private repositories use an authorized distribution endpoint rather than putting a GitHub access token into the APK.
