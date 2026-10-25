# CI Notes

## Extra Part: Secrets
As asked, the repository has been configured to no longer contain secrets. [Here](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/commit/ff0b9401d2dc6b1921f8c25c6b57f73d417e8b88) is the exact commit in which all secrets were removed from the repository. All vital secrets still in the repository before this commit have been changed.
## Part 1: First Pipeline

To introduce a compiler error, I removed the opening brace used in the class declaration for `ProductController.java`. The below image shows the introduced bug on the left, as well as its corresponding fix on the right.

![an intentional bug which breaks compilation.](images/ci-intentional-bug.png)

The below links redirect to both the failing and passing pipelines:
- [The Failed Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972615928)
- [The Passing Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972632932)

The job log verifies that the missing open brace was the root of the build failure. This can be seen in line 980 of the failing build's job log, which reads: 

`
[ERROR] /builds/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/src/main/java/com/fantastic/catalog/ProductController.java:[14,31] '{' expected
`.

Lines 981 through 1001 also show errors from java compilation, each of which reads `class, interface, enum, or record expected` for various lines in ProductController. These are a result of the missing open brace, causing java to read methods it detects as outside any class.

## Part 2: Stages, unit tests, artifacts

To introduce a failed test case, I modified a business rule in `ProductService.java` which asserts that a product's quantity cannot be increased after it is discontinued. The below image shows where the bug was introduced (and subsequently fixed). 
![A bug which breaks two unit tests](images/unit-test-breaking-bug.png)

The relevant pipelines are listed below:
- [The Failed Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972977890)
- [The Passing Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972998701)
  
As a result of the bug, one test failed and one test threw an error. The job logs of [the failed unit test stage](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/jobs/17356720953) report which tests broke:

- `updateRejectsDiscontinuedStockIncrease()` 
- `updateAcceptsDiscontinuedStockAtOrBelowOriginal()`

The failure of these tests makes sense since they are related to the business rule which was intentionally broken.

***Why the build stage stayed green:*** The build stage only verifies if the code compiles, and does not run any unit tests. The introduced bug did not raise any compilation errors, causing the build stage to pass.