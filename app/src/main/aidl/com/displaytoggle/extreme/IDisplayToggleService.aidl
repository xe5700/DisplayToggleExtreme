package com.displaytoggle.extreme;

interface IDisplayToggleService {
    int toggleDisplays(int mode, in int[] whitelistDisplayIds);
}
