const CalculatorDecimal = Decimal.clone({
    precision: 16,
    rounding: Decimal.ROUND_HALF_EVEN,
    toExpNeg: -7,
    toExpPos: 16
});

const calculatorOperators = new Map([
    ['+', (left, right) => left.plus(right)],
    ['−', (left, right) => left.minus(right)],
    ['×', (left, right) => left.times(right)],
    ['÷', (left, right) => left.dividedBy(right)]
]);

class Calculator {
    #entry = '0';
    #expression = '';
    #mode = 'entry';
    #left = null;
    #pending = null;
    #lastOperation = null;

    press(key) {
        const isNumberKey = /^[0-9.]$/.test(key);
        if (key === 'AC' || (this.#mode === 'error' && isNumberKey)) {
            this.#clear();
        }
        if (this.#mode === 'error') return this.#display();

        try {
            if (isNumberKey) {
                this.#enter(key);
            } else if (calculatorOperators.has(key)) {
                this.#selectOperator(key);
            } else {
                switch (key) {
                    case '⌫': this.#erase(); break;
                    case '±': this.#toggleSign(); break;
                    case '%': this.#percent(); break;
                    case '=': this.#evaluate(); break;
                }
            }
        } catch (error) {
            if (!(error instanceof RangeError)) throw error;
            this.#clear();
            this.#entry = 'Error';
            this.#expression = 'Arithmetic error';
            this.#mode = 'error';
        }
        return this.#display();
    }

    #display() {
        return {value: this.#entry.replaceAll('-', '−'), expression: this.#expression};
    }

    #clear() {
        this.#entry = '0';
        this.#expression = '';
        this.#mode = 'entry';
        this.#left = null;
        this.#pending = null;
        this.#lastOperation = null;
    }

    #enter(key) {
        if (this.#mode !== 'entry') {
            if (this.#pending === null) {
                this.#clear();
            } else {
                this.#entry = '0';
                this.#mode = 'entry';
            }
        }

        if (key === '.') {
            if (!this.#entry.includes('.')) this.#entry += '.';
            return;
        }
        if (this.#entry.replace(/[^0-9]/g, '').length >= CalculatorDecimal.precision) return;

        switch (this.#entry) {
            case '0': this.#entry = key; break;
            case '-0': this.#entry = '-' + key; break;
            default: this.#entry += key;
        }
    }

    #erase() {
        if (this.#mode === 'entry') {
            this.#entry = this.#entry.slice(0, -1);
            if (this.#entry === '' || this.#entry === '-') this.#entry = '0';
        }
    }

    #toggleSign() {
        if (this.#mode === 'operator') {
            this.#entry = '-0';
            this.#mode = 'entry';
        } else {
            this.#entry = this.#entry.startsWith('-') ? this.#entry.slice(1) : '-' + this.#entry;
            if (this.#mode === 'result') {
                this.#expression = '';
                this.#lastOperation = null;
            }
        }
    }

    #percent() {
        let value = this.#number().dividedBy(100);
        if (this.#pending === '+' || this.#pending === '−') {
            value = this.#left.times(value);
        }
        this.#entry = this.#format(value);
        this.#mode = 'transformed';
        this.#lastOperation = null;
        if (this.#pending === null) this.#expression = '';
    }

    #selectOperator(key) {
        if (this.#pending !== null && this.#mode !== 'operator') {
            this.#entry = this.#format(this.#apply(this.#pending, this.#left, this.#number()));
        }
        this.#left = this.#number();
        this.#pending = key;
        this.#expression = `${this.#display().value} ${key}`;
        this.#mode = 'operator';
        this.#lastOperation = null;
    }

    #evaluate() {
        if (this.#pending !== null) {
            this.#lastOperation = {operator: this.#pending, right: this.#number()};
            this.#pending = null;
        } else {
            this.#left = this.#number();
        }
        if (this.#lastOperation === null) return;

        const {operator, right} = this.#lastOperation;
        this.#expression = `${this.#format(this.#left)} ${operator} ${this.#format(right)} =`.replaceAll('-', '−');
        this.#entry = this.#format(this.#apply(operator, this.#left, right));
        this.#mode = 'result';
    }

    #apply(operator, left, right) {
        return calculatorOperators.get(operator)(left, right);
    }

    #number() {
        return new CalculatorDecimal(this.#entry);
    }

    #format(value) {
        if (!value.isFinite()) throw new RangeError('Arithmetic error');
        return value.toString().replace('e', 'E');
    }
}
