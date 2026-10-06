## Testing Notes
### Part 3:
1. Line and Branch coverage was 100% for each class tested. I excluded any entities, DAOs, and the exception classes.
2. Mutation coverage was 100%, killing 57 mutants across both classes.

My tests already have no gaps with test coverage.

### Part 4:
My original tests for ProductAvailabilityPolicy are shown here:
![original test cases](images/original_tests.png)
Here's the line and branch coverage:
![Line/Branch coverage of ProductAvailabilityPolicy is 100%](images/product_availability_line_coverage.png)
Here's the mutation test score:
![Mutation testing](images/mutation_coverage.png)

Table results:

| | JaCoCo line | JaCoCo branch | PiTest Mutation score|
|--|--|--|--|
| Before | 100% | 100% | 0% |
| After | 100% | 100% | 100% |

### Part 5:
1. The tests reported 100% coverage because technically all lines were being run. regardless of whether or not anything was asserted.
2. First, I added the proper assertions to each test which covered every branch. This ended up killing 5/7 of the mutants. Next, I added some more testing to the boundaries of the second and third parts of the conditional (`requestedQuantity > 0 && stockQuantity > requestedQuantity`). This killed the final two mutants.
3. My tests for the original classes were able to cover all mutants. Definitely for the future though, I'll be careful to test for as many edge cases as possible, since 100% coverage isn't always impactful. I'm also curious if there's kinds of cases which mutation testing doesn't even cover.