<#-- Лист підтвердження реєстрації.
     Змінні: username, confirmUrl, logoUrl, subject. -->
<#include "layout/header.ftl">

<h2 style="margin:0 0 16px 0; font-size:22px; color:#111827;">Вітаємо, ${username}!</h2>

<p style="margin:0 0 12px 0;">Ви зареєструвалися в каталозі книг BookApp.</p>
<p style="margin:0 0 20px 0;">Щоб увійти, підтвердіть свою пошту:</p>

<table role="presentation" cellpadding="0" cellspacing="0" style="margin-bottom:20px;">
  <tr>
    <td style="background:#2b5fd9; border-radius:6px;">
      <a href="${confirmUrl}" style="display:inline-block; padding:10px 18px; color:#ffffff; text-decoration:none; font-weight:bold;">Підтвердити акаунт</a>
    </td>
  </tr>
</table>

<p style="margin:0; color:#6b7280; font-size:13px;">Якщо кнопка не працює, відкрийте посилання: ${confirmUrl}</p>
<p style="margin:8px 0 0 0; color:#6b7280; font-size:13px;">Якщо ви не реєструвалися, просто проігноруйте цей лист.</p>

<#include "layout/footer.ftl">
