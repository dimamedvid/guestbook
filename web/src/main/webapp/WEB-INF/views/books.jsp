<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<!doctype html>
<html lang="uk">
<head>
  <meta charset="utf-8">
  <title><c:out value="${catalogTitle}"/></title>
  <style>
    body { font-family: system-ui, sans-serif; max-width: 760px; margin: 2rem auto; padding: 0 1rem; }
    form.search { display: flex; gap: .5rem; flex-wrap: wrap; margin-bottom: 1rem; }
    li { margin: .3rem 0; }
    .muted { color: #666; }
    nav { display: flex; gap: 1rem; align-items: center; margin-top: 1rem; }
  </style>
</head>
<body>
<h1><c:out value="${catalogTitle}"/></h1>

<form class="search" method="get" action="${pageContext.request.contextPath}/books">
  <input type="text" name="q" value="<c:out value='${q}'/>" placeholder="Назва або автор">
  <select name="sort">
    <option value="title"    ${sort == 'title'    ? 'selected' : ''}>Назва (А–Я)</option>
    <option value="-title"   ${sort == '-title'   ? 'selected' : ''}>Назва (Я–А)</option>
    <option value="author"   ${sort == 'author'   ? 'selected' : ''}>Автор (А–Я)</option>
    <option value="pubYear"  ${sort == 'pubYear'  ? 'selected' : ''}>Рік (старі спочатку)</option>
    <option value="-pubYear" ${sort == '-pubYear' ? 'selected' : ''}>Рік (нові спочатку)</option>
  </select>
  <select name="size">
    <c:forEach var="s" items="5,10,20">
      <option value="${s}" ${result.size == s ? 'selected' : ''}>${s} на сторінці</option>
    </c:forEach>
  </select>
  <button type="submit">Шукати</button>
</form>

<p class="muted">Знайдено: ${result.total}</p>

<c:if test="${empty result.items}">
  <p>Нічого не знайдено.</p>
</c:if>
<ul>
  <c:forEach var="book" items="${result.items}">
    <li>
      <a href="${pageContext.request.contextPath}/books/${book.id}"><c:out value="${book.title}"/></a>
      <span class="muted">– <c:out value="${book.author}"/> (${book.pubYear})</span>
    </li>
  </c:forEach>
</ul>

<c:if test="${result.totalPages > 1}">
  <nav>
    <c:if test="${result.hasPrevious}">
      <c:url var="prevUrl" value="/books">
        <c:param name="q" value="${q}"/><c:param name="sort" value="${sort}"/>
        <c:param name="size" value="${result.size}"/><c:param name="page" value="${result.page - 1}"/>
      </c:url>
      <a href="${prevUrl}">← Попередня</a>
    </c:if>
    <span>Сторінка ${result.page + 1} з ${result.totalPages}</span>
    <c:if test="${result.hasNext}">
      <c:url var="nextUrl" value="/books">
        <c:param name="q" value="${q}"/><c:param name="sort" value="${sort}"/>
        <c:param name="size" value="${result.size}"/><c:param name="page" value="${result.page + 1}"/>
      </c:url>
      <a href="${nextUrl}">Наступна →</a>
    </c:if>
  </nav>
</c:if>
</body>
</html>
