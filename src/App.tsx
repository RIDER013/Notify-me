/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useState } from 'react';
import { Settings, BatteryCharging, Power } from 'lucide-react';

export default function App() {
  const [isOn, setIsOn] = useState<boolean>(false);
  const [statusMessage, setStatusMessage] = useState<string>('');

  const handleOpenAutostart = () => {
    setStatusMessage("Opening phone Battery / Autostart Settings...");
    setTimeout(() => setStatusMessage(''), 3000);
  };

  const handleOpenAccessibility = () => {
    setStatusMessage("Opening phone Accessibility Settings...");
    setTimeout(() => setStatusMessage(''), 3000);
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

      {/* Main Center: Master Toggle & 2 Direct Permission Buttons */}
      <main className="w-full max-w-sm flex-1 flex flex-col items-center justify-center py-6 space-y-6">
        
        {/* Master Switch Card */}
        <div className="w-full flex items-center justify-between bg-slate-50 border border-slate-200 px-5 py-4 rounded-2xl shadow-sm">
          <div>
            <h3 className="text-xs font-bold text-slate-800">Lift Wake Master Switch</h3>
            <p className="text-[11px] text-slate-500">Enable or disable service</p>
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

        {/* 2 Direct Permission Buttons */}
        <div className="w-full space-y-3">
          <p className="text-xs font-bold text-slate-700">Required Permissions &amp; Settings:</p>
          
          <button
            onClick={handleOpenAutostart}
            className="w-full py-3.5 px-4 rounded-2xl bg-slate-900 hover:bg-slate-800 text-white font-bold text-xs shadow-md flex items-center justify-center gap-2 transition cursor-pointer"
          >
            <BatteryCharging className="w-4 h-4 text-amber-400" />
            <span>1. Enable Autostart / Battery</span>
          </button>

          <button
            onClick={handleOpenAccessibility}
            className="w-full py-3.5 px-4 rounded-2xl bg-slate-900 hover:bg-slate-800 text-white font-bold text-xs shadow-md flex items-center justify-center gap-2 transition cursor-pointer"
          >
            <Settings className="w-4 h-4 text-cyan-400" />
            <span>2. Enable Accessibility Service</span>
          </button>
        </div>

        {statusMessage && (
          <div className="w-full bg-cyan-50 border border-cyan-200 text-cyan-800 text-xs p-3 rounded-xl text-center font-medium animate-fade-in">
            {statusMessage}
          </div>
        )}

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
