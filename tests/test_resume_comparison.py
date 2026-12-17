import csv
from io import StringIO
import unittest

from resume_comparison import summarize


HEADER = 'pair,method,expected_cue,selected_cue,attempts\n'


def compare(rows):
    return summarize(csv.DictReader(StringIO(HEADER + rows)))


class ResumeComparisonTest(unittest.TestCase):
    def test_pairs_correctness_and_only_compares_attempts_when_both_are_correct(self):
        result = compare('a,manual,top,top,4\na,rail,top,top,1\n'
                         'b,manual,end,end,3\nb,rail,end,middle,1\n'
                         'c,manual,top,,2\nc,rail,top,top,1\n')
        self.assertEqual(result, {
            'pairs': 3, 'manual_correct': 2, 'rail_correct': 2,
            'both_correct': 1, 'median_attempts_saved_when_both_correct': 3,
        })

    def test_incomplete_duplicate_and_unmatched_targets_are_rejected(self):
        for rows in ('a,manual,top,top,2\n', 'a,manual,top,top,2\na,manual,top,top,2\n',
                     'a,manual,end,end,2\na,rail,top,top,1\n'):
            with self.subTest(rows=rows), self.assertRaises(ValueError):
                compare(rows)

    def test_when_neither_is_correct_speed_gain_is_not_reported(self):
        result = compare('a,manual,top,bottom,3\na,rail,top,,1\n')
        self.assertIsNone(result['median_attempts_saved_when_both_correct'])

    def test_ambiguous_csv_header_cannot_hide_the_original_selected_cue(self):
        ambiguous = (
            'pair,method,expected_cue,selected_cue,attempts,selected_cue\n'
            'a,manual,top,top,2,top\na,rail,top,bottom,1,top\n'
        )
        with self.assertRaisesRegex(ValueError, 'Duplicate CSV column'):
            summarize(csv.DictReader(StringIO(ambiguous)))

    def test_groups_by_measured_order_without_assuming_row_order(self):
        data = HEADER.rstrip() + ',run\n' + (
            'a,rail,top,top,1,2\na,manual,top,top,4,1\n'
            'b,manual,top,top,2,2\nb,rail,top,bottom,3,1\n'
        )
        result = summarize(csv.DictReader(StringIO(data)))
        by_order = result['by_first_method']
        self.assertEqual(by_order['manual']['median_attempts_saved_when_both_correct'], 3)
        self.assertEqual(by_order['rail']['rail_correct'], 0)
        self.assertIsNone(by_order['rail']['median_attempts_saved_when_both_correct'])

    def test_ordered_pairs_require_exactly_one_first_and_one_second_run(self):
        header = HEADER.rstrip() + ',run\n'
        for invalid in ('1', '', '3'):
            with self.subTest(run=invalid), self.assertRaisesRegex(ValueError, 'run'):
                data = header + f'a,manual,top,top,2,1\na,rail,top,top,1,{invalid}\n'
                summarize(csv.DictReader(StringIO(data)))

    def test_empty_and_negative_counts_are_rejected(self):
        for rows in ('', 'a,rail,top,top,-1\n'):
            with self.subTest(rows=rows), self.assertRaises(ValueError):
                compare(rows)
