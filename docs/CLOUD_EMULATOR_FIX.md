# Cloud Android smoke test

The GitHub-hosted Linux runner may not expose KVM hardware acceleration. The Android emulator workflow therefore enables the emulator's TCG software CPU mode with `ANDROID_I_WANT_MY_TCG=yes`, uses a smaller Pixel 2 virtual device, and allows a longer boot timeout. This is a compatibility fallback; it can be much slower than a hardware-accelerated emulator.
