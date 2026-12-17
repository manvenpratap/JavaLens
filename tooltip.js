/**
 * tooltip.js — Auto-flipping accessible tooltip controller for JavaLens
 * Supports hover/focus activation, viewport auto-flip & clamping, Escape/scroll dismiss,
 * and WCAG role="tooltip" + aria-describedby wiring.
 */
(function () {
  'use strict';

  let activeTooltip = null;
  let activeTrigger = null;

  function getTooltipElement() {
    let el = document.getElementById('universal-tooltip-popover');
    if (el) return el;
    el = document.createElement('div');
    el.id = 'universal-tooltip-popover';
    el.className = 'uni-tooltip';
    el.setAttribute('role', 'tooltip');
    el.setAttribute('aria-hidden', 'true');
    document.body.appendChild(el);
    return el;
  }

  function positionTooltip(trigger, tooltip, preferredPos) {
    const trigRect = trigger.getBoundingClientRect();
    const ttRect = tooltip.getBoundingClientRect();
    const margin = 8;
    const vpW = window.innerWidth;
    const vpH = window.innerHeight;

    let pos = preferredPos || 'top';
    if (pos === 'top' && trigRect.top - ttRect.height - margin < 0 && trigRect.bottom + ttRect.height + margin <= vpH) {
      pos = 'bottom';
    } else if (pos === 'bottom' && trigRect.bottom + ttRect.height + margin > vpH && trigRect.top - ttRect.height - margin >= 0) {
      pos = 'top';
    } else if (pos === 'left' && trigRect.left - ttRect.width - margin < 0 && trigRect.right + ttRect.width + margin <= vpW) {
      pos = 'right';
    } else if (pos === 'right' && trigRect.right + ttRect.width + margin > vpW && trigRect.left - ttRect.width - margin >= 0) {
      pos = 'left';
    }

    let top = 0;
    let left = 0;
    if (pos === 'top') {
      top = trigRect.top - ttRect.height - margin;
      left = trigRect.left + (trigRect.width / 2) - (ttRect.width / 2);
    } else if (pos === 'bottom') {
      top = trigRect.bottom + margin;
      left = trigRect.left + (trigRect.width / 2) - (ttRect.width / 2);
    } else if (pos === 'left') {
      top = trigRect.top + (trigRect.height / 2) - (ttRect.height / 2);
      left = trigRect.left - ttRect.width - margin;
    } else {
      top = trigRect.top + (trigRect.height / 2) - (ttRect.height / 2);
      left = trigRect.right + margin;
    }

    left = Math.max(margin, Math.min(left, vpW - ttRect.width - margin));
    top = Math.max(margin, Math.min(top, vpH - ttRect.height - margin));

    tooltip.style.top = `${Math.round(top)}px`;
    tooltip.style.left = `${Math.round(left)}px`;
    tooltip.setAttribute('data-position', pos);
  }

  function show(trigger, text, preferredPos) {
    if (!text) return;
    if (activeTrigger && activeTrigger !== trigger) hide();
    const tooltip = getTooltipElement();
    tooltip.textContent = text;
    tooltip.style.display = 'block';
    tooltip.setAttribute('aria-hidden', 'false');
    positionTooltip(trigger, tooltip, preferredPos || trigger.getAttribute('data-tooltip-pos') || 'top');
    trigger.setAttribute('aria-describedby', tooltip.id);
    activeTooltip = tooltip;
    activeTrigger = trigger;
  }

  function hide() {
    if (!activeTooltip) return;
    activeTooltip.style.display = 'none';
    activeTooltip.setAttribute('aria-hidden', 'true');
    if (activeTrigger) activeTrigger.removeAttribute('aria-describedby');
    activeTooltip = null;
    activeTrigger = null;
  }

  function init() {
    if (window.__javaLensTooltipInit) return;
    window.__javaLensTooltipInit = true;

    document.addEventListener('mouseenter', (e) => {
      const trigger = e.target.closest?.('[data-tooltip]');
      if (trigger) show(trigger, trigger.getAttribute('data-tooltip'));
    }, true);

    document.addEventListener('mouseleave', (e) => {
      const trigger = e.target.closest?.('[data-tooltip]');
      if (trigger && trigger === activeTrigger) hide();
    }, true);

    document.addEventListener('focusin', (e) => {
      const trigger = e.target.closest?.('[data-tooltip]');
      if (trigger) show(trigger, trigger.getAttribute('data-tooltip'));
    }, true);

    document.addEventListener('focusout', (e) => {
      const trigger = e.target.closest?.('[data-tooltip]');
      if (trigger && trigger === activeTrigger) hide();
    }, true);

    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && activeTooltip) hide();
    });

    document.addEventListener('pointerdown', (e) => {
      if (activeTooltip && !e.target.closest?.('#universal-tooltip-popover')) hide();
    });

    window.addEventListener('scroll', hide, true);
  }

  window.UniversalTooltip = { init, show, hide };
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
