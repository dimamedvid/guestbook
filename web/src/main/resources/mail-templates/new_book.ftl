<#-- Лист "Нова книга в каталозі".
     Змінні моделі: title, author, year (число), added (дата додавання), id, bookUrl, logoUrl, subject,
     comments (список рядків, може бути порожнім).
     Автоекранування HTML увімкнене в EmailFreemarkerConfig, тому ${title} безпечно виводить будь-який текст. -->
<#include "layout/header.ftl">

<h2 style="margin:0 0 16px 0; font-size:22px; color:#111827;">Нова книга додана до каталогу</h2>

<#-- стилізована панель повідомлення -->
<table role="presentation" width="100%" cellpadding="0" cellspacing="0"
       style="background:#eef4ff; border:1px solid #c7d7fb; border-left:4px solid #2b5fd9; border-radius:6px; margin-bottom:16px;">
  <tr>
    <td style="padding:14px 18px;">
      <p style="margin:0 0 6px 0;">Назва: <b>${title}</b></p>
      <p style="margin:0 0 6px 0;">Автор: <b>${author}</b></p>
      <#-- ?c – число без розділювача тисяч (1840, а не 1 840) -->
      <p style="margin:0;">Рік видання: <b>${year?c}</b></p>
    </td>
  </tr>
</table>

<#-- умовний блок: книги, видані до 2000 року -->
<#if year < 2000>
<table role="presentation" width="100%" cellpadding="0" cellspacing="0"
       style="background:#fff7e6; border:1px solid #f5d49a; border-radius:6px; margin-bottom:16px;">
  <tr>
    <td style="padding:10px 18px; color:#a36b00;">
      <b>Раритетне видання!</b> Книзі вже ${(.now?string("yyyy")?number - year)?c} р.
    </td>
  </tr>
</table>
</#if>

<#if comments?has_content>
<p style="margin:0 0 6px 0;"><b>Відгуки:</b></p>
<ul style="margin:0 0 16px 0; padding-left:20px;">
  <#list comments as c>
  <li style="margin-bottom:4px;">${c}</li>
  </#list>
</ul>
</#if>

<p style="margin:20px 0;">
  <a href="${bookUrl}"
     style="background:#2b5fd9; color:#ffffff; padding:10px 18px; text-decoration:none; border-radius:6px; display:inline-block;">
    Переглянути книгу
  </a>
</p>

<p style="margin:0 0 16px 0; color:#6b7280; font-size:13px;">
  Дата додавання: ${added?string("yyyy-MM-dd HH:mm")}
</p>

<#include "layout/footer.ftl">
