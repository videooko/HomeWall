package com.homewall.kiosk.core

/**
 * Generates idempotent Shadow-DOM CSS/JS injection compatible with Android 7.0+ WebView (Chrome 102+)
 * to hide Home Assistant's top header and left sidebar without HACS kiosk-mode.
 */
object HaKioskInjector {

    private const val STYLE_ID = "homewall-ha-style"

    fun buildInjectionScript(hide: Boolean): String {
        val hideLiteral = if (hide) "true" else "false"
        return """
            (function() {
              try {
                window.__homewallHideHa = $hideLiteral;
                var STYLE_ID = '$STYLE_ID';

                function setStyle(root, css) {
                  if (!root) return;
                  var existing = root.getElementById ? root.getElementById(STYLE_ID) : root.querySelector('#' + STYLE_ID);
                  if (!window.__homewallHideHa) {
                    if (existing && existing.parentNode) existing.parentNode.removeChild(existing);
                    return;
                  }
                  if (!existing) {
                    existing = document.createElement('style');
                    existing.id = STYLE_ID;
                    existing.type = 'text/css';
                    existing.textContent = css;
                    root.appendChild(existing);
                  } else if (existing.textContent !== css) {
                    existing.textContent = css;
                  }
                }

                function applyToHomeAssistant() {
                  var ha = document.querySelector('home-assistant');
                  if (!ha || !ha.shadowRoot) return;
                  var main = ha.shadowRoot.querySelector('home-assistant-main');
                  if (!main || !main.shadowRoot) return;

                  setStyle(
                    main.shadowRoot,
                    'ha-sidebar, app-drawer { display: none !important; width: 0 !important; visibility: hidden !important; }' +
                    'ha-drawer { --mdc-drawer-width: 0px !important; }'
                  );

                  var drawer = main.shadowRoot.querySelector('ha-drawer');
                  if (drawer && drawer.shadowRoot) {
                    setStyle(
                      drawer.shadowRoot,
                      '.mdc-drawer { display: none !important; width: 0px !important; visibility: hidden !important; }' +
                      '.mdc-drawer-app-content { margin-left: 0px !important; padding-left: 0px !important; }'
                    );
                  }

                  var resolver = main.shadowRoot.querySelector('partial-panel-resolver');
                  if (resolver) {
                    var panels = resolver.children;
                    for (var i = 0; i < panels.length; i++) {
                      var panel = panels[i];
                      if (!panel || !panel.shadowRoot) continue;
                      if (panel.tagName === 'HA-PANEL-LOVELACE') {
                        var huiRoot = panel.shadowRoot.querySelector('hui-root');
                        if (huiRoot && huiRoot.shadowRoot) {
                          setStyle(
                            huiRoot.shadowRoot,
                            ':host { --header-height: 0px !important; }' +
                            '.header, app-header, ha-top-app-bar-fixed > header, .toolbar { display: none !important; height: 0px !important; visibility: hidden !important; }' +
                            '#view { min-height: 100vh !important; padding-top: 0px !important; margin-top: 0px !important; }'
                          );
                        }
                      } else if (panel.shadowRoot.querySelector('ha-top-app-bar-fixed, app-header, .header')) {
                        setStyle(
                          panel.shadowRoot,
                          ':host { --header-height: 0px !important; }' +
                          '.header, app-header, ha-top-app-bar-fixed > header, .toolbar { display: none !important; height: 0px !important; visibility: hidden !important; }'
                        );
                      }
                    }
                  }
                }

                window.__homewallApplyHaKiosk = applyToHomeAssistant;
                applyToHomeAssistant();

                if (!window.__homewallHideHa) {
                  if (window.__homewallHaTimer) {
                    clearInterval(window.__homewallHaTimer);
                    window.__homewallHaTimer = null;
                  }
                  return;
                }

                if (!window.__homewallHaEventsBound) {
                  window.__homewallHaEventsBound = true;
                  window.addEventListener('location-changed', function() {
                    if (window.__homewallApplyHaKiosk) setTimeout(window.__homewallApplyHaKiosk, 100);
                  });
                  window.addEventListener('popstate', function() {
                    if (window.__homewallApplyHaKiosk) setTimeout(window.__homewallApplyHaKiosk, 100);
                  });
                }

                if (!window.__homewallHaTimer) {
                  window.__homewallHaTimer = setInterval(function() {
                    if (window.__homewallHideHa && window.__homewallApplyHaKiosk) {
                      window.__homewallApplyHaKiosk();
                    }
                  }, 1000);
                }
              } catch (e) {}
            })();
        """.trimIndent()
    }
}
