# Development controls

The Android Develop JNI entry accepts native-order direct buffers of 16 bytes per input pixel, 4 per output pixel and exactly 1101 floats of settings. Input uses linear ACEScg, output uses RGBA8. Return 0 means success. Keep all buffers alive and do not access them concurrently.

Prefix the profile with LUT mix, exposure EV, contrast, exponent, saturation, detail, halation, horizontal blur radius, tangential blur radius, hue radians, gain, film density and Display P3 flag. Neutral prefix is [0,0,1,1,1,0,0,0,0,0,1,0,0]. The JNI entry uses cross.cube. Browser callers pass their own cube and separate controls to render.mjs after initializing wasm-bindgen.

The remaining 1088 floats are 272 consecutive vectors of four floats, also returned by default_profile(). Values are in the range -4 to 4. Start with the neutral profile before updating individual channels.

| Index | Components |
| --- | --- |
| 0–256 | R, G, B and luma spline samples at index / 256 |
| 257–264 | Hue shift in turns, relative saturation, lightness offset, reserved. Bands centered at 0, 30, 60, 120, 180, 240, 270 and 300 degrees |
| 265 | Shadows, highlights, blacks, whites |
| 266 | Temperature, tint, vibrance, dehaze |
| 267 | Vignette, radial distortion, chromatic shift, purple defringe |
| 268–270 | Shadow, midtone and highlight RGB offsets, fourth value reserved |
| 271 | Texture, noise reduction, bloom, grain |

Lens blur, film compression and color controls use analytic approximations. They have not been calibrated against specific physical lenses or film stocks.
