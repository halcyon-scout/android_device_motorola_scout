// SPDX-License-Identifier: Apache-2.0
// Exercise the real qpnp threshold algorithm without touching sysfs.
#include "MotorolaLimits.h"
#include <cassert>
#include <string>
#include <vector>

struct Nodes {
    int low = 70, high = 80;
    bool failNextUpper = false, clamp = false;
    std::vector<std::string> writes;
    bool read(int& l, int& h) {
        l = low;
        h = high;
        return true;
    }
    bool lower(int n) {
        writes.push_back("L" + std::to_string(n));
        low = n;
        return true;
    }
    bool upper(int n) {
        writes.push_back("U" + std::to_string(n));
        if (failNextUpper) {
            failNextUpper = false;
            return false;
        }
        high = (n == -1 && low != -1) ? 100 : (clamp && n != -1 ? 98 : n);
        return true;
    }
};

int main() {
    Nodes n;
    assert(motorola::apply(n, 70, 80) && n.writes.empty());
    assert(!motorola::apply(n, 95, 85) && n.writes.empty());
    assert(!motorola::apply(n, 0, 90) && n.writes.empty());
    assert(motorola::apply(n, 75, 85));
    assert((n.writes == std::vector<std::string>{"L-1", "U-1", "U85", "L75"}));
    assert(motorola::apply(n, 0, 100) && n.low == -1 && n.high == -1);
    n.failNextUpper = true;
    assert(!motorola::apply(n, 70, 80) && n.low == -1 && n.high == -1);
    n.clamp = true;
    assert(!motorola::apply(n, 70, 80) && n.low == -1 && n.high == -1);
}
