<#-- Шапка листа: відкриває HTML і загальну "картку" листа, показує логотип.
     Поштові клієнти (Gmail, Outlook) не підтримують зовнішній CSS і <style> повністю,
     тому верстка таблицями, а стилі прописані прямо в атрибутах style (inline CSS). -->
<!DOCTYPE html>
<html lang="uk">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>${subject}</title>
</head>
<body style="margin:0; padding:0; background:#f3f4f6; font-family:Arial, Helvetica, sans-serif; color:#1f2937;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background:#f3f4f6; padding:24px 0;">
  <tr>
    <td align="center">
      <table role="presentation" width="600" cellpadding="0" cellspacing="0"
             style="max-width:600px; width:100%; background:#ffffff; border:1px solid #e5e7eb; border-radius:10px;">
        <tr>
          <td style="padding:24px 32px; border-bottom:3px solid #2b5fd9;">
            <img src="${logoUrl}" alt="BookApp" width="150" style="width:150px; display:block; border:0;">
          </td>
        </tr>
        <tr>
          <td style="padding:28px 32px 8px 32px; font-size:15px; line-height:1.5;">
