/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useState } from 'react';
import { Settings, ShieldCheck, Power } from 'lucide-react';

export default function App() {
  const [isOn, setIsOn] = useState<boolean>(false);
  const [accessibilityEnabled, setAccessibilityEnabled] = useState<boolean>(false);

  const handleOpenAccessibility = () => {
    alert("In the Android app, this opens phone Accessibility Settings so you can enable 'RIDER Lift Wake'.");
    setAccessibilityEnabled(true);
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

      {/* Main Center: Toggle Switch & Accessibility Button */}
      <main className="w-full max-w-sm flex-1 flex flex-col items-center justify-center py-6 space-y-4">
        
        {/* Toggle Switch Card */}
        <div className="w-full flex items-center justify-between bg-slate-50 border border-slate-200 px-5 py-4 rounded-2xl shadow-sm">
          <div>
            <h3 className="text-xs font-bold text-slate-800">Lift Wake Service</h3>
            <p className="text-[11px] text-slate-500">Master toggle switch</p>
          </div>
          <button
            onClick={() => setIsOn(!isOn)}
            className={`w-12 h-7 rounded-full transition-colors relative p-1 cursor-pointer shadow-inner ${
              isOn ? 'bg-slate-900' : 'bg-slate-300'
            }`}
          >
            <div className={`w-5 h-5 rounded-full bg-white shadow-md transition-transform ${
              isOn ? 'translate-x-5' : 'translate-x-0'
            }`} />
          </button>
        </div>

        {/* Accessibility Button */}
        <div className="w-full space-y-2">
          <button
            onClick={handleOpenAccessibility}
            className="w-full py-3.5 px-4 rounded-2xl bg-slate-900 hover:bg-slate-800 text-white font-bold text-xs shadow-md flex items-center justify-center gap-2 transition cursor-pointer"
          >
            <Settings className="w-4 h-4 text-cyan-400" />
            <span>1-Tap Open Accessibility Settings</span>
          </button>

          <p className="text-[11px] text-slate-400 text-center px-2 leading-relaxed">
            {accessibilityEnabled 
              ? '✓ Accessibility Service connected & active.' 
              : 'Required: Enable \'RIDER Lift Wake\' in Accessibility Settings so the app can run in background and wake screen.'}
          </p>
        </div>

      </main>

      {/* Footer Status */}
      <footer className="w-full max-w-sm text-center pb-4">
        <p className="text-[10px] text-slate-400 font-medium">
          RIDER Lift Wake • Native Android & Accessibility Service
        </p>
      </footer>

    </div>
  );
}
