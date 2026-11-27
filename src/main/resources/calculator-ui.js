const output = document.querySelector('#value');
const expression = document.querySelector('#expression');
const buttons = new Map([...document.querySelectorAll('[data-key]')].map(button => [button.dataset.key, button]));
const shortcuts = new Map(Object.entries({
    Escape: 'AC', Delete: 'AC', Backspace: '⌫', Enter: '=',
    '-': '−', '*': '×', '/': '÷', F9: '±'
}));
const calculator = new Calculator();

function fitDisplay() {
    output.style.fontSize = '';
    const naturalSize = parseFloat(getComputedStyle(output).fontSize);
    if (output.scrollWidth > output.clientWidth) {
        output.style.fontSize = `${naturalSize * output.clientWidth / output.scrollWidth}px`;
    }
}

function press(key) {
    const display = calculator.press(key);
    output.textContent = display.value;
    expression.textContent = display.expression;
    fitDisplay();
}

for (const [key, button] of buttons) {
    button.addEventListener('click', () => press(key));
}

document.addEventListener('keydown', event => {
    if (event.altKey || event.ctrlKey || event.metaKey) return;
    if (event.key === 'Enter' && event.target.matches?.('button:focus-visible')) return;

    const key = shortcuts.get(event.key) ?? event.key;
    const button = buttons.get(key);
    if (!button) return;

    event.preventDefault();
    press(key);
    button.classList.add('pressed');
    setTimeout(() => button.classList.remove('pressed'), 100);
});

window.addEventListener('resize', fitDisplay);
