// Ждём загрузки DOM
document.addEventListener('DOMContentLoaded', function() {
    // Находим все чекбоксы удаления файлов
    const deleteCheckboxes = document.querySelectorAll('input[name="delete_files"]');

    // Функция обновления зачёркивания для конкретного чекбокса
    function updateStrike(checkbox) {
        // Ищем label, связанный с этим чекбоксом (по id или как соседний элемент)
        let label = null;
        if (checkbox.id) {
            label = document.querySelector(`label[for="${checkbox.id}"]`);
        }
        // Если не нашли по id, ищем родительский <li> и внутри него label
        if (!label) {
            const li = checkbox.closest('li');
            if (li) {
                label = li.querySelector('label');
            }
        }
        if (label) {
            if (checkbox.checked) {
                label.classList.add('striked-file');
            } else {
                label.classList.remove('striked-file');
            }
        }
    }

    // Применить текущее состояние при загрузке (если какие-то чекбоксы уже отмечены)
    deleteCheckboxes.forEach(checkbox => {
        updateStrike(checkbox);
        // Добавить обработчик на изменение
        checkbox.addEventListener('change', function() {
            updateStrike(this);
        });
    });
});