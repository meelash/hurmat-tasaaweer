// Quick Settings toggle to pause and resume blurring, plus a top-bar icon
// shown only while paused, as a reminder.

import GObject from 'gi://GObject';
import * as Main from 'resource:///org/gnome/shell/ui/main.js';
import {QuickToggle, SystemIndicator} from 'resource:///org/gnome/shell/ui/quickSettings.js';

const ICON = 'view-conceal-symbolic';

const BlurToggle = GObject.registerClass(
class BlurToggle extends QuickToggle {
    constructor() {
        super({title: 'Blur pictures', iconName: ICON, toggleMode: true, checked: true});
    }
});

export const BlurIndicator = GObject.registerClass(
class BlurIndicator extends SystemIndicator {
    // onChanged(paused) is called when the user flips the toggle.
    constructor(onChanged) {
        super();
        this._icon = this._addIndicator();
        this._icon.iconName = ICON;
        this._toggle = new BlurToggle();
        this._toggle.connect('notify::checked', () => {
            this._update();
            onChanged(!this._toggle.checked);
        });
        this.quickSettingsItems.push(this._toggle);
        this._detectorRunning = false;
        this._update();
        Main.panel.statusArea.quickSettings.addExternalIndicator(this);
    }

    setDetectorRunning(running) {
        this._detectorRunning = running;
        this._update();
    }

    _update() {
        const paused = !this._toggle.checked;
        this._icon.visible = paused;
        this._toggle.subtitle = paused ? 'Paused'
            : this._detectorRunning ? null : 'Detector not running';
    }

    destroy() {
        this.quickSettingsItems.forEach(item => item.destroy());
        super.destroy();
    }
});
