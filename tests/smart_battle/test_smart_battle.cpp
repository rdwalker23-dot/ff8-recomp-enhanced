#include "../../src/ffnx_port/smart_battle.h"
#include <cassert>
#include <iostream>

int main() {
    using ff8_smart::effective_speed;
    using ff8_smart::ConfirmGate;
    assert(effective_speed(1.5, true, true) == 1.0);
    assert(effective_speed(1.5, true, false) == 1.5);
    assert(effective_speed(3.0, true, true) == 1.0);
    assert(effective_speed(1.5, false, true) == 1.5);
    assert(effective_speed(1.0, true, true) == 1.0);
    ConfirmGate g;
    constexpr auto attack = 0x0107000000000000ULL;
    constexpr auto target = 0x0116000000000000ULL;
    constexpr auto magic = 0x01160400004C8820ULL;
    constexpr auto magicTarget = 0x01160900004C8820ULL;
    constexpr auto nextCharacter = 0x0207000000000000ULL;
    // A press is visible in its original window, then suppressed in the next.
    assert(!g.allow(attack, false));
    assert(g.allow(attack, true));
    assert(g.allow(attack, true)); // polling again before the command changes is OK
    assert(!g.allow(target, true));
    assert(!g.allow(target, true));
    assert(!g.allow(target, false));
    assert(g.allow(target, true));
    // Two different menus can reuse the same handler: substate still matters.
    assert(!g.allow(magic, false));
    assert(g.allow(magic, true));
    assert(!g.allow(magicTarget, true));
    assert(!g.allow(magicTarget, false));
    assert(g.allow(magicTarget, true));
    // Holding a button through the end of the action must not confirm next turn.
    assert(g.allow(0, true));
    assert(!g.allow(nextCharacter, true));
    assert(!g.allow(nextCharacter, false));
    assert(g.allow(nextCharacter, true));
    assert(!g.allow(nextCharacter, false));
    assert(g.allow(0, true)); // ordinary controls outside battle windows unchanged
    assert(!g.allow(0, false));
    std::cout << "Smart Battle policy tests passed\n";
}
