/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { registerPlugin } from '@capacitor/core';

export interface BluetoothRemotePluginInterface {
  setBrightness(options: { brightness: number }): Promise<void>;
  setScreenPower(options: { on: boolean }): Promise<void>;
  adjustVolume(options: { direction: 'up' | 'down' }): Promise<void>;
  injectKeyboardKey(options: { key: string }): Promise<void>;
}

export const BluetoothRemote = registerPlugin<BluetoothRemotePluginInterface>('BluetoothRemotePlugin');
