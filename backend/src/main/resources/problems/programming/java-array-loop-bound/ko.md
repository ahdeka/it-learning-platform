---
title: 배열 전체를 도는 for문 조건
---
아래 코드는 배열 `nums`의 모든 원소를 더해 출력한다. 빈칸에 들어갈 코드를 입력하시오.

```java
int[] nums = {3, 1, 4, 1, 5};
int sum = 0;

for (int i = 0; i < {{blank}}; i++) {
    sum += nums[i];
}

System.out.println(sum); // 14
```

<!-- explanation -->
Java 배열의 길이는 필드 `length`로 얻는다. 메서드가 아니므로 괄호를 붙이지 않는다.

- 배열: `nums.length`
- 문자열: `str.length()` (메서드)
- 컬렉션: `list.size()` (메서드)

인덱스는 0부터 시작하므로 조건은 `i < nums.length`다. `<=`를 쓰면 마지막에 `nums[5]`에 접근해 `ArrayIndexOutOfBoundsException`이 발생한다.
