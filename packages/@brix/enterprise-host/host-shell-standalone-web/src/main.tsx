async function initializeDefaultShareScope(): Promise<void> {
  if (typeof __webpack_init_sharing__ === 'function') {
    await __webpack_init_sharing__('default');
  }
}

function renderStartupError(): void {
  const root = document.getElementById('root');
  if (!root) {
    return;
  }

  const shell = document.createElement('main');
  shell.style.boxSizing = 'border-box';
  shell.style.display = 'grid';
  shell.style.minHeight = '100%';
  shell.style.placeItems = 'center';
  shell.style.padding = '24px';

  const panel = document.createElement('section');
  panel.setAttribute('role', 'alert');
  panel.style.background = '#ffffff';
  panel.style.border = '1px solid #d1d5db';
  panel.style.borderRadius = '8px';
  panel.style.boxShadow = '0 1px 3px rgb(17 24 39 / 0.08)';
  panel.style.padding = '20px';
  panel.style.width = 'min(420px, 100%)';

  const title = document.createElement('h1');
  title.textContent = '暂时打不开';
  title.style.color = '#991b1b';
  title.style.fontSize = '18px';
  title.style.fontWeight = '700';
  title.style.letterSpacing = '0';
  title.style.margin = '0 0 8px';

  const message = document.createElement('p');
  message.textContent = '请稍后再试。如果一直打不开，请联系管理员。';
  message.style.color = '#4b5563';
  message.style.fontSize = '14px';
  message.style.letterSpacing = '0';
  message.style.lineHeight = '1.5';
  message.style.margin = '0 0 16px';

  const retry = document.createElement('button');
  retry.type = 'button';
  retry.textContent = '重试';
  retry.style.background = '#ffffff';
  retry.style.border = '1px solid #6b7280';
  retry.style.borderRadius = '6px';
  retry.style.color = '#111827';
  retry.style.cursor = 'pointer';
  retry.style.font = 'inherit';
  retry.style.fontSize = '14px';
  retry.style.padding = '6px 16px';
  retry.addEventListener('click', () => window.location.reload());

  panel.append(title, message, retry);
  shell.append(panel);
  root.replaceChildren(shell);
}

initializeDefaultShareScope()
  .then(() => import('./bootstrap'))
  .then(({ bootstrap }) => bootstrap())
  .catch((error: unknown) => {
    console.error('The console did not start', error);
    renderStartupError();
  });
