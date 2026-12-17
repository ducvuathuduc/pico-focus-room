"""Summarize paired, explicitly collected PICO reading-resume observations."""
import argparse
import csv
import json
import statistics


def summarize(rows):
    if isinstance(rows, csv.DictReader):
        header = rows.fieldnames or []
        if len(header) != len(set(header)):
            raise ValueError('Duplicate CSV column')
    pairs = {}
    order = {}
    methods = ('manual', 'rail')
    for row in rows:
        fields = ('pair', 'method', 'expected_cue', 'selected_cue', 'attempts')
        if None in row or any(row.get(field) is None for field in fields):
            raise ValueError('Malformed CSV row')
        pair, method, expected, selected, raw_attempts = (row[f].strip() for f in fields)
        if not pair or method not in methods or not expected:
            raise ValueError('Each row needs a pair ID, method and expected cue')
        attempts = int(raw_attempts)
        if attempts < 0 or (selected and attempts == 0):
            raise ValueError('Attempts must be nonnegative, and a selection needs an attempt')
        record = pairs.setdefault(pair, {})
        if method in record:
            raise ValueError(f'Duplicate method for pair {pair}')
        record[method] = (expected, expected == selected, attempts)
        if 'run' in row:
            run = (row['run'] or '').strip()
            if run not in ('1', '2'):
                raise ValueError(f'Invalid run number for pair {pair}')
            order.setdefault(pair, {})[method] = run

    if not pairs:
        raise ValueError('No paired observations')
    cohorts = {method: [] for method in methods}
    for pair, record in pairs.items():
        if set(record) != set(methods):
            raise ValueError(f'Missing method for pair {pair}')
        manual, rail = (record[m] for m in methods)
        if manual[0] != rail[0]:
            raise ValueError(f'Mismatched target for pair {pair}')
        if order:
            positions = order.get(pair, {})
            if set(positions.values()) != {'1', '2'}:
                raise ValueError(f'Expected run 1 and run 2 for pair {pair}')
            first = next(method for method in methods if positions[method] == '1')
            cohorts[first].append(record)
    result = scores(pairs.values())
    if order:
        result['by_first_method'] = {method: scores(records) for method, records in cohorts.items()}
    return result


def scores(records):
    results = dict.fromkeys(('manual', 'rail'), 0)
    deltas = []
    for record in records:
        for method, (_, correct, _) in record.items():
            results[method] += correct
        manual, rail = record['manual'], record['rail']
        if manual[1] and rail[1]:
            deltas.append(manual[2] - rail[2])
    return {
        'pairs': len(records), 'manual_correct': results['manual'], 'rail_correct': results['rail'],
        'both_correct': len(deltas),
        'median_attempts_saved_when_both_correct': statistics.median(deltas) if deltas else None,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('observations')
    args = parser.parse_args()
    try:
        with open(args.observations, encoding='utf-8', newline='') as source:
            result = summarize(csv.DictReader(source))
    except (OSError, ValueError) as error:
        parser.exit(2, f'Cannot compare: {error}\n')
    print(json.dumps(result, indent=2))


if __name__ == '__main__':
    main()
