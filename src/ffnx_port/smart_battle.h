// Optional FF8Recomp Enhanced prototype. No engine-specific addresses in this policy.
#pragma once
#include <cstdint>

namespace ff8_smart {
// Pause the boost, not the render mode. The selected booster stays selected.
inline double effective_speed(double selected, bool enabled, bool choosing) {
    return enabled && choosing && selected > 1.0 ? 1.0 : selected;
}

// Prevent a held confirm from crossing from one interactive battle window to another.
// Input is sampled by the game, not Android key-repeat events. Keep the mask until
// the physical or injected button is released. Do not interfere outside battle menus.
struct ConfirmGate {
    std::uint64_t previous_context = 0;
    bool previously_down = false;
    bool blocked = false;

    bool allow(std::uint64_t context, bool down) {
        if (!down) blocked = false;
        if (down && previously_down && context && context != previous_context)
            blocked = true;
        previously_down = down;
        previous_context = context;
        return down && (!context || !blocked);
    }
};
}  // namespace ff8_smart
