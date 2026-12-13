<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!doctype html>
<html lang="uk">
<head>
  <meta charset="utf-8">
  <title><c:out value="${book.title}"/></title>
  <style>
    body { font-family: system-ui, sans-serif; max-width: 760px; margin: 2rem auto; padding: 0 1rem; }
    li { margin: .5rem 0; }
    .muted { color: #666; font-size: .9em; }
    form.add { display: grid; gap: .5rem; max-width: 420px; }
    form.inline { display: inline; }
  </style>
</head>
<body>
<p><a href="${pageContext.request.contextPath}/books">← <c:out value="${catalogTitle}"/></a></p>

<h1><c:out value="${book.title}"/></h1>
<p><i><c:out value="${book.author}"/></i>, ${book.pubYear}</p>

<h3>Відгуки</h3>
<c:if test="${empty comments}">
  <p>Ще немає відгуків.</p>
</c:if>
<ul>
  <c:forEach var="cm" items="${comments}">
    <li>
      <b><c:out value="${cm.author}"/>:</b> <c:out value="${cm.text}"/>
      <span class="muted">(${cm.createdAt})</span>
      <form class="inline" method="post" action="${pageContext.request.contextPath}/books/${book.id}/comments">
        <input type="hidden" name="_method" value="delete">
        <input type="hidden" name="commentId" value="${cm.id}">
        <button type="submit">Видалити</button>
      </form>
    </li>
  </c:forEach>
</ul>
<p class="muted">Відгук можна видалити лише протягом 24 годин після створення.</p>

<h3>Додати відгук</h3>
<form class="add" method="post" action="${pageContext.request.contextPath}/books/${book.id}/comments">
  <input type="text" name="author" placeholder="Ваше ім'я" required maxlength="64">
  <textarea name="text" placeholder="Ваш відгук" required maxlength="1000" rows="3"></textarea>
  <button type="submit">Додати</button>
</form>
</body>
</html>
