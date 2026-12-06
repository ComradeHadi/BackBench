# CS 204 · Recursion & the Call Stack

Lecture 7. Reading: chapter 5.

## Recursion

A recursive function solves a problem by calling itself on a smaller version of the same problem.
Every recursive function needs a base case that returns an answer without making another call.
The recursive case reduces the input so that each call moves closer to the base case.
Without a base case the calls never stop and the program eventually throws a stack overflow error.

## The call stack

The call stack is the region of memory that records which functions are currently running.
Each call pushes a new stack frame that stores the parameters, local variables and return address.
When a function returns, its stack frame is popped and execution continues at the return address.
The stack has a fixed size, so very deep recursion can exhaust it even when the logic is correct.

## Example: factorial

The factorial of n is n multiplied by the factorial of n minus one, and the factorial of zero is one.
Calling factorial(4) pushes five frames before the base case returns and the stack starts to unwind.
During unwinding each frame multiplies its own value of n by the result returned from the frame above.

## Recursion versus iteration

Any recursive algorithm can be rewritten as an iterative loop that manages an explicit stack.
Tail recursion is a special form where the recursive call is the very last operation in the function.
Kotlin can turn a tail-recursive function into a loop when it is marked with the tailrec modifier.
Memoization stores results that were already computed so a naive Fibonacci becomes linear time.
