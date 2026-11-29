/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useState } from 'react';
import { ShieldCheck, Power, Zap } from 'lucide-react';

export default function App() {
  const [isOn, setIsOn] = useState<boolean>(false);
  const [permissionGranted, setPermissionGranted] = useState<boolean>(false);

  const handleToggle = (nextState: boolean) => {
    if (nextState && !permissionGranted) {
      // Simulate requesting accessibility & battery permissions upon toggle ON
      const confirmAcc = window.confirm("RIDER Lift Wake requires Accessibility & Battery Exemption permissions to wake the screen when picking up your phone. Open Settings now?");
      if (confirmAcc) {
        setPermissionGranted(true);
        setIsOn(true);
      } else {
        setIsOn(false);
      }
    } else {
      setIsOn(nextState);
    }
  };

  return (
    <div className="min-h-screen bg-white text-slate-900 flex flex-col items-center justify-between p-6 selection:bg-cyan-500 selection:text-white">
      
      {/* Top Branding & 2-Line Text */}
      <header className="w-full max-w-sm text-center pt-8 space-y-2">
        <span className="text-[11px] font-bold tracking-widest text-slate-400 uppercase">rider</span>
        <div className="space-y-1">
          <h1 className="text-xl font-extrabold text-slate-900 tracking-tight">Lift Wake</h1>
          <p className="text-xs text-slate-500 max-w-xs mx-auto leading-relaxed">
            Automatic screen wake on physical pickup gesture. Reduces power button wear.
          </p>
        </div>
      </header>

      {/* Main Center: Clean Toggle Switch */}
      <main className="w-full max-w-sm flex-1 flex flex-col items-center justify-center py-6 space-y-4">
        
        <div className="w-full flex items-center justify-between bg-slate-50 border border-slate-200 px-6 py-5 rounded-2xl shadow-sm">
          <div>
            <h3 className="text-sm font-bold text-slate-800">Lift Wake Service</h3>
            <p className="text-[11px] text-slate-500">
              {isOn ? 'Active (Permissions granted)' : 'Toggle ON to setup permissions'}
            </p>
          </div>
          <button
            onClick={() => handleToggle(!isOn)}
            className={`w-12 h-7 rounded-full transition-colors relative p-1 cursor-pointer shadow-inner ${
              isOn ? 'bg-slate-900' : 'bg-slate-300'
            }`}
          >
            <div className={`w-5 h-5 rounded-full bg-white shadow-md transition-transform ${
              isOn ? 'translate-x-5' : 'translate-x-0'
            }`} />
          </button>
        </div>

        <p className="text-[11px] text-slate-400 text-center px-4 leading-relaxed">
          Turning the toggle ON will automatically verify and request Accessibility &amp; Battery Exemption permissions.
        </p>

      </main>

      {/* Footer Status */}
      <footer className="w-full max-w-sm text-center pb-4">
        <p className="text-[10px] text-slate-400 font-medium">
          RIDER Lift Wake • Native Android &amp; Accessibility Service
        </p>
      </footer>

    </div>
  );
}
