# CI Notes

## Part 1: First Pipeline

To introduce a compiler error, I removed the opening brace used in the class declaration for `ProductController.java`. The below image shows the introduced bug on the left, as well as its corresponding fix on the right.

![images/ci-intentional-bug.png](images/ci-intentional-bug.png)

The below links redirect to both the failing and passing pipelines:
- [The Failed Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972615928)
- [The Passing Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972632932)

The job log verifies that the missing open brace was the root of the build failure. This can be seen in line 980 of the failing build's job log, which reads: 

`
[ERROR] /builds/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/src/main/java/com/fantastic/catalog/ProductController.java:[14,31] '{' expected
`.

Lines 981 through 1001 also show errors from java compilation, each of which reads `class, interface, enum, or record expected` for various lines in ProductController. These are a result of the missing open brace, causing java to read methods it detects as outside any class.
