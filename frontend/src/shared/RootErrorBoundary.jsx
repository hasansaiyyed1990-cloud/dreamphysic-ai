import React, { Component } from 'react';

export class RootErrorBoundary extends Component {
  state = { hasError: false };

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  componentDidCatch(error, info) {
    console.error('Application render failed', error, info);
  }

  reloadScreen = () => {
    this.setState({ hasError: false });
    try {
      window.location.reload();
    } catch { /* ignore */ }
  };

  render() {
    if (!this.state.hasError) return this.props.children;

    return (
      <main
        role="alert"
        className="flex min-h-screen min-h-dvh flex-col items-center justify-center gap-4 p-6 text-center text-white"
        style={{ background: '#05070c' }}
      >
        <div className="w-12 h-12 rounded-2xl bg-teal/15 border border-teal/30 flex items-center justify-center text-2xl">⚠️</div>
        <h1 className="text-xl font-bold">DreamPhysic AI hit a snag</h1>
        <p className="max-w-md text-sm text-white/65">An unexpected error stopped this screen. Tap Reload Screen to continue — your data is safe.</p>
        <button
          type="button"
          onClick={this.reloadScreen}
          className="rounded-xl border border-teal-300/40 bg-teal-300/15 px-5 py-3 font-semibold text-teal-100 shadow-[0_0_24px_rgba(45,212,191,0.18)]"
        >
          Reload Screen
        </button>
      </main>
    );
  }
}
