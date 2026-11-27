const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

const browser = vm.createContext();
const resources = path.resolve(__dirname, '../../main/resources');
for (const script of ['vendor/decimal.js', 'calculator-model.js']) {
    vm.runInContext(fs.readFileSync(path.join(resources, script), 'utf8'), browser, {filename: script});
}
const Calculator = vm.runInContext('Calculator', browser);

function press(keys, calculator = new Calculator()) {
    let display;
    for (const key of keys) display = calculator.press(key);
    return {...display};
}

test('adds decimals exactly', () => {
    assert.deepEqual(press('0.1+0.2='), {value: '0.3', expression: '0.1 + 0.2 ='});
});

test('uses the left operand as the base of an additive percentage', () => {
    assert.equal(press('200+10%=').value, '220');
});

test('uses a fraction when multiplying by a percentage', () => {
    assert.equal(press('200×10%=').value, '20');
});

test('chains operations and repeats equals', () => {
    assert.equal(press('2+3×5==').value, '125');
});

test('replaces a pending operator and resets on new input', () => {
    const calculator = new Calculator();
    assert.equal(press('2+−3=', calculator).value, '−1');
    assert.deepEqual(press('4', calculator), {value: '4', expression: ''});
});

test('recovers from division by zero', () => {
    const calculator = new Calculator();
    assert.deepEqual(press('5÷0=', calculator), {value: 'Error', expression: 'Arithmetic error'});
    assert.equal(press('6', calculator).value, '6');
});

test('edits signed decimal input', () => {
    assert.equal(press('2±.7⌫6').value, '−2.6');
});

test('rounds to 16 significant digits with ties to even', () => {
    assert.equal(press('1234567890123456+.5=').value, '1234567890123456');
    assert.equal(press('1234567890123457+.5=').value, '1234567890123458');
});

test('renders small numbers in scientific notation', () => {
    assert.equal(press('1÷10000000=').value, '1E−7');
    assert.equal(press('1±÷10000000=').value, '−1E−7');
});
