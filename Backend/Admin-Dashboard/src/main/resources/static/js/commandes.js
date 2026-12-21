document.addEventListener('DOMContentLoaded', () => {
    const searchInput = document.querySelector('[data-order-search]');
    const statusSelect = document.querySelector('[data-order-status]');
    const rows = [...document.querySelectorAll('[data-order-row]')];
    const emptyRow = document.querySelector('[data-order-filter-empty]');
    const form = document.querySelector('[data-order-form]');
    const lineList = document.querySelector('[data-order-line-list]');
    const lineTemplate = document.querySelector('#order-line-template');
    const addLineButton = document.querySelector('[data-add-order-line]');
    const restaurantSelect = document.querySelector('[data-order-restaurant]');
    const modeSelect = document.querySelector('[data-order-mode]');
    const addressField = document.querySelector('[data-delivery-address]');
    const totalLabel = document.querySelector('[data-order-total]');
    const submitButton = form?.querySelector('[type="submit"]');
    const formHint = form?.querySelector('[data-order-form-hint]');
    const deleteModal = document.querySelector('[data-order-delete-modal]');
    const deleteDialog = deleteModal?.querySelector('.order-delete-dialog');
    const deleteCancelButton = deleteModal?.querySelector('[data-order-delete-cancel]');
    const deleteConfirmButton = deleteModal?.querySelector('[data-order-delete-confirm]');
    let pendingDeleteForm = null;
    let previousDeleteFocus = null;
    let previousBodyOverflow = '';
    let deleteModalTimer;

    const closeDeleteModal = () => {
        if (!deleteModal || !pendingDeleteForm) return;
        const modalToClose = deleteModal;
        pendingDeleteForm = null;
        modalToClose.classList.remove('is-open');
        modalToClose.setAttribute('aria-hidden', 'true');
        document.body.style.overflow = previousBodyOverflow;
        window.clearTimeout(deleteModalTimer);
        deleteModalTimer = window.setTimeout(() => {
            modalToClose.hidden = true;
        }, 240);
        previousDeleteFocus?.focus();
    };

    const openDeleteModal = (deleteForm) => {
        if (!deleteModal || !deleteDialog || !deleteCancelButton || !deleteConfirmButton
            || deleteForm.dataset.deleteSubmitting === 'true') {
            return;
        }
        pendingDeleteForm = deleteForm;
        previousDeleteFocus = document.activeElement;
        previousBodyOverflow = document.body.style.overflow;
        window.clearTimeout(deleteModalTimer);
        deleteCancelButton.disabled = false;
        deleteConfirmButton.disabled = false;
        deleteConfirmButton.textContent = 'Oui, supprimer';
        deleteModal.hidden = false;
        deleteModal.setAttribute('aria-hidden', 'false');
        document.body.style.overflow = 'hidden';
        requestAnimationFrame(() => deleteModal.classList.add('is-open'));
        deleteCancelButton.focus();
    };

    document.querySelectorAll('[data-order-delete-form]').forEach((deleteForm) => {
        deleteForm.addEventListener('submit', (event) => {
            if (deleteForm.dataset.deleteApproved !== 'true') {
                event.preventDefault();
                openDeleteModal(deleteForm);
                return;
            }
            if (deleteForm.dataset.deleteSubmitting === 'true') {
                event.preventDefault();
                return;
            }
            deleteForm.dataset.deleteApproved = 'false';
            deleteForm.dataset.deleteSubmitting = 'true';
            const button = deleteForm.querySelector('[data-order-delete-trigger]');
            if (button) {
                button.disabled = true;
                button.setAttribute('aria-busy', 'true');
            }
        });
    });

    deleteCancelButton?.addEventListener('click', closeDeleteModal);
    deleteModal?.addEventListener('click', (event) => {
        if (event.target === deleteModal) closeDeleteModal();
    });
    deleteConfirmButton?.addEventListener('click', () => {
        if (!pendingDeleteForm || deleteConfirmButton.disabled) return;
        const deleteForm = pendingDeleteForm;
        const submitButton = deleteForm.querySelector('[data-order-delete-trigger]');
        deleteConfirmButton.disabled = true;
        deleteCancelButton.disabled = true;
        deleteConfirmButton.textContent = 'Suppression…';
        deleteForm.dataset.deleteApproved = 'true';
        closeDeleteModal();
        if (typeof deleteForm.requestSubmit === 'function') {
            deleteForm.requestSubmit(submitButton);
        } else {
            submitButton?.click();
        }
    });

    document.addEventListener('keydown', (event) => {
        if (!deleteModal || deleteModal.hidden) return;
        if (event.key === 'Escape') {
            closeDeleteModal();
            return;
        }
        if (event.key === 'Tab') {
            const focusable = [deleteCancelButton, deleteConfirmButton].filter((button) => button && !button.disabled);
            if (!focusable.length) return;
            const first = focusable[0];
            const last = focusable[focusable.length - 1];
            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault();
                last.focus();
            } else if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault();
                first.focus();
            }
        }
    });

    const successAlert = document.querySelector('.success-alert');
    if (successAlert && /^La commande #\d+ a été supprimée\.$/.test(successAlert.textContent.trim())) {
        successAlert.textContent = 'Commande supprimée avec succès';
        successAlert.classList.add('order-delete-toast');
        window.setTimeout(() => {
            successAlert.classList.add('is-leaving');
            window.setTimeout(() => successAlert.remove(), 260);
        }, 4000);
    }

    const applyFilters = () => {
        const search = (searchInput?.value || '').trim().toLocaleLowerCase('fr');
        const status = statusSelect?.value || '';
        let visibleCount = 0;

        rows.forEach((row) => {
            const matchesSearch = (row.dataset.search || '').toLocaleLowerCase('fr').includes(search);
            const matchesStatus = !status || row.dataset.status === status;
            const visible = matchesSearch && matchesStatus;
            row.hidden = !visible;
            if (visible) visibleCount += 1;
        });

        if (emptyRow) emptyRow.hidden = visibleCount > 0;
    };

    searchInput?.addEventListener('input', applyFilters);
    statusSelect?.addEventListener('change', applyFilters);

    const syncSubmitState = () => {
        if (!form || !submitButton) return;
        const servicesReady = form.dataset.orderServicesReady === 'true';
        const fieldsValid = form.checkValidity();
        submitButton.disabled = !servicesReady || !fieldsValid;
        if (formHint) {
            formHint.hidden = servicesReady && fieldsValid;
            formHint.textContent = servicesReady
                ? 'Renseignez le client, le restaurant, l’adresse et au moins un plat.'
                : 'Les services Commande, Restaurant et Menu doivent être disponibles avec des plats actifs.';
        }
    };

    const filterProductsByRestaurant = () => {
        const restaurantId = restaurantSelect?.value || '';
        lineList?.querySelectorAll('[data-order-product]').forEach((select) => {
            const selected = select.selectedOptions[0];
            select.querySelectorAll('option[data-restaurant]').forEach((option) => {
                option.hidden = !restaurantId || option.dataset.restaurant !== restaurantId;
            });
            if (selected?.dataset.restaurant && selected.dataset.restaurant !== restaurantId) {
                select.value = '';
            }
        });
        updateEstimatedTotal();
    };

    const updateEstimatedTotal = () => {
        if (!totalLabel || !lineList) return;
        const subtotal = [...lineList.querySelectorAll('[data-order-line]')].reduce((sum, row) => {
            const product = row.querySelector('[data-order-product]')?.selectedOptions[0];
            const price = Number(product?.dataset.price || 0);
            const quantity = Number(row.querySelector('[data-order-quantity]')?.value || 0);
            return sum + (Number.isFinite(price) && Number.isFinite(quantity) ? price * quantity : 0);
        }, 0);
        const delivery = modeSelect?.value === 'LIVRAISON' && subtotal > 0 ? 3 : 0;
        totalLabel.textContent = `${new Intl.NumberFormat('fr-TN', {
            minimumFractionDigits: 3,
            maximumFractionDigits: 3
        }).format(subtotal + delivery)} TND`;
        syncSubmitState();
    };

    const updateAddressRequirement = () => {
        if (addressField) addressField.required = true;
        updateEstimatedTotal();
    };

    const addLine = () => {
        if (!lineList || !lineTemplate) return;
        const index = lineList.querySelectorAll('[data-order-line]').length;
        const fragment = lineTemplate.content.cloneNode(true);
        fragment.querySelectorAll('[name]').forEach((field) => {
            field.name = field.name.replace('__INDEX__', String(index));
        });
        lineList.append(fragment);
        filterProductsByRestaurant();
    };

    const reindexLines = () => {
        lineList?.querySelectorAll('[data-order-line]').forEach((row, index) => {
            row.querySelectorAll('[name^="lignesCommande["]').forEach((field) => {
                field.name = field.name.replace(/lignesCommande\[\d+]/, `lignesCommande[${index}]`);
            });
        });
    };

    lineList?.addEventListener('change', (event) => {
        if (event.target.matches('[data-order-product]')) updateEstimatedTotal();
    });
    lineList?.addEventListener('input', (event) => {
        if (event.target.matches('[data-order-quantity]')) updateEstimatedTotal();
    });
    lineList?.addEventListener('click', (event) => {
        const button = event.target.closest('[data-remove-order-line]');
        if (!button) return;
        const row = button.closest('[data-order-line]');
        const currentRows = [...lineList.querySelectorAll('[data-order-line]')];
        if (currentRows.length <= 1) {
            const select = row.querySelector('[data-order-product]');
            if (select) select.value = '';
            const quantity = row.querySelector('[data-order-quantity]');
            if (quantity) quantity.value = '1';
        } else {
            row.remove();
            reindexLines();
        }
        updateEstimatedTotal();
    });

    addLineButton?.addEventListener('click', addLine);
    restaurantSelect?.addEventListener('change', filterProductsByRestaurant);
    modeSelect?.addEventListener('change', updateAddressRequirement);
    form?.addEventListener('input', syncSubmitState);
    form?.addEventListener('change', syncSubmitState);

    if (form) {
        filterProductsByRestaurant();
        updateAddressRequirement();
    }
});
